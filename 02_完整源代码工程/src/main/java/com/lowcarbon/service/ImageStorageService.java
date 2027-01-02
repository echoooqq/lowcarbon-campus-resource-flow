package com.lowcarbon.service;

import com.lowcarbon.dao.ItemDao;
import com.lowcarbon.dao.ItemImageDao;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemImage;
import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.exception.DaoException;
import com.lowcarbon.factory.DaoFactory;
import net.coobird.thumbnailator.Thumbnails;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 物品图片本地存储业务逻辑层。
 * <p>
 * 存储方案：图片文件保存在本地目录（默认 {@code ./images/items}，可通过系统属性
 * {@code lowcarbon.image.dir} 覆盖），数据库 {@code item_image} 表只记录相对文件名与元数据。
 * 保存前使用 Thumbnailator 校验并压缩图片（最长边限制为 800px，JPEG 质量 0.85）。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ImageStorageService {

    private static final Logger LOGGER = Logger.getLogger(ImageStorageService.class.getName());

    /** 图片存储目录的系统属性名。 */
    public static final String PROPERTY_IMAGE_DIR = "lowcarbon.image.dir";

    /** 默认图片存储目录（相对当前工作目录）。 */
    public static final String DEFAULT_IMAGE_DIR = "images/items";

    /** 单张图片最大原始文件大小：5 MB。 */
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    /** 允许的原图像素总数上限（防超大分辨率图片耗尽内存）。 */
    public static final long MAX_PIXELS = 40_000_000L;

    /** 压缩后最长边像素。 */
    public static final int MAX_DIMENSION = 800;

    /** JPEG 压缩质量（0.0 ~ 1.0）。 */
    public static final double JPEG_QUALITY = 0.85;

    /** 支持的图片扩展名（小写）。 */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "bmp");

    private final ItemImageDao itemImageDao;
    private final ItemDao itemDao;
    private final Path storageDir;

    /**
     * 使用默认 DAO 实现与系统属性指定的存储目录构造。
     */
    public ImageStorageService() {
        this(DaoFactory.getItemImageDao(), DaoFactory.getItemDao(), defaultStorageDir());
    }

    /**
     * 使用指定 DAO 与默认存储目录构造。
     *
     * @param itemImageDao 物品图片 DAO
     * @param itemDao      物品 DAO
     */
    public ImageStorageService(ItemImageDao itemImageDao, ItemDao itemDao) {
        this(itemImageDao, itemDao, defaultStorageDir());
    }

    /**
     * 使用指定 DAO 与存储目录构造（便于单元测试注入临时目录）。
     *
     * @param itemImageDao 物品图片 DAO
     * @param itemDao      物品 DAO
     * @param storageDir   图片存储目录
     */
    public ImageStorageService(ItemImageDao itemImageDao, ItemDao itemDao, Path storageDir) {
        this.itemImageDao = itemImageDao;
        this.itemDao = itemDao;
        this.storageDir = storageDir.toAbsolutePath().normalize();
    }

    private static Path defaultStorageDir() {
        String configured = System.getProperty(PROPERTY_IMAGE_DIR);
        if (configured == null || configured.isBlank()) {
            return Paths.get(DEFAULT_IMAGE_DIR);
        }
        return Paths.get(configured.trim());
    }

    // ==================== 查询 ====================

    /**
     * 查询物品的图片记录。
     *
     * @param itemId 物品 ID
     * @return 图片记录；不存在返回 null
     */
    public ItemImage findByItemId(Long itemId) {
        if (itemId == null) {
            return null;
        }
        try {
            return itemImageDao.findByItemId(itemId);
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "查询物品图片失败: itemId=" + itemId, e);
            throw new BusinessException("查询物品图片失败", e);
        }
    }

    /**
     * 解析图片记录对应的本地文件。
     *
     * @param image 图片记录
     * @return 存在的本地文件；记录为空或文件缺失返回 null
     */
    public File resolveImageFile(ItemImage image) {
        if (image == null || image.getFilePath() == null || image.getFilePath().isBlank()) {
            return null;
        }
        Path path = storageDir.resolve(image.getFilePath()).normalize();
        if (!path.startsWith(storageDir) || !Files.isRegularFile(path)) {
            return null;
        }
        return path.toFile();
    }

    // ==================== 保存 / 替换 ====================

    /**
     * 保存（或替换）物品图片。
     * <p>
     * 校验顺序：权限 → 文件存在/扩展名/大小 → 真实图片解析 → 压缩落盘 → 写库 → 清理旧文件。
     *
     * @param itemId     物品 ID
     * @param operatorId 操作者 ID（必须是物品发布者）
     * @param sourceFile 用户选择的本地图片文件
     * @return 保存后的图片记录
     */
    public ItemImage saveItemImage(Long itemId, Long operatorId, File sourceFile) {
        if (itemId == null || operatorId == null) {
            throw new BusinessException("物品 ID 和操作者 ID 不能为空");
        }
        if (sourceFile == null) {
            throw new BusinessException("请选择图片文件");
        }
        Item item = itemOrThrow(itemId);
        if (!operatorId.equals(item.getPublisherId())) {
            throw new BusinessException("只能管理自己发布的物品的图片");
        }
        validateSourceFile(sourceFile);

        String originalName = sourceFile.getName();
        String inputExt = extensionOf(originalName);
        String outputExt = "png".equals(inputExt) ? "png" : "jpg";
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + outputExt;
        Path target = storageDir.resolve(fileName);
        // 临时文件保留正确扩展名：Thumbnailator 结合 outputFormat 与扩展名确定输出格式
        Path temp = storageDir.resolve(fileName + ".tmp." + outputExt);

        try {
            Files.createDirectories(storageDir);
            Thumbnails.Builder<File> builder = Thumbnails.of(sourceFile)
                    .size(MAX_DIMENSION, MAX_DIMENSION)
                    .outputFormat(outputExt);
            if (!"png".equals(outputExt)) {
                builder.outputQuality(JPEG_QUALITY);
            }
            builder.toFile(temp.toFile());
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            deleteFileQuietly(temp);
            deleteFileQuietly(target);
            LOGGER.log(Level.SEVERE, "图片压缩保存失败: source=" + sourceFile.getAbsolutePath(), e);
            throw new BusinessException("图片保存失败，请稍后再试", e);
        }

        try {
            ItemImage existing = itemImageDao.findByItemId(itemId);
            long sizeBytes = Files.size(target);
            ItemImage record = new ItemImage(itemId, fileName, originalName,
                    sizeBytes, System.currentTimeMillis());
            if (existing == null) {
                itemImageDao.insert(record);
            } else {
                record.setImageId(existing.getImageId());
                itemImageDao.updateByItemId(record);
            }
            if (existing != null) {
                deleteFileQuietly(existing.getFilePath());
            }
            LOGGER.log(Level.INFO, "物品图片保存成功: itemId={0}, file={1}, sizeBytes={2}",
                    new Object[]{itemId, fileName, sizeBytes});
            return record;
        } catch (DaoException | IOException e) {
            deleteFileQuietly(fileName);
            LOGGER.log(Level.SEVERE, "保存物品图片记录失败: itemId=" + itemId, e);
            throw new BusinessException("保存图片失败，请稍后再试", e);
        }
    }

    // ==================== 删除 ====================

    /**
     * 删除物品图片（同时删除数据库记录与本地文件）。
     *
     * @param itemId     物品 ID
     * @param operatorId 操作者 ID（必须是物品发布者）
     */
    public void deleteItemImage(Long itemId, Long operatorId) {
        if (itemId == null || operatorId == null) {
            throw new BusinessException("物品 ID 和操作者 ID 不能为空");
        }
        Item item = itemOrThrow(itemId);
        if (!operatorId.equals(item.getPublisherId())) {
            throw new BusinessException("只能管理自己发布的物品的图片");
        }
        try {
            ItemImage existing = itemImageDao.findByItemId(itemId);
            if (existing == null) {
                throw new BusinessException("该物品暂无图片");
            }
            itemImageDao.deleteByItemId(itemId);
            deleteFileQuietly(existing.getFilePath());
            LOGGER.log(Level.INFO, "物品图片删除成功: itemId={0}, file={1}",
                    new Object[]{itemId, existing.getFilePath()});
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "删除物品图片记录失败: itemId=" + itemId, e);
            throw new BusinessException("删除图片失败，请稍后再试", e);
        }
    }

    // ==================== 内部校验与辅助 ====================

    /**
     * 校验源图片文件的扩展名、大小，并通过 ImageIO 实际解码确认是有效图片。
     */
    private void validateSourceFile(File sourceFile) {
        if (!sourceFile.isFile()) {
            throw new BusinessException("图片文件不存在");
        }
        String ext = extensionOf(sourceFile.getName());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("仅支持 JPG / JPEG / PNG / BMP 格式的图片");
        }
        long length = sourceFile.length();
        if (length <= 0) {
            throw new BusinessException("图片文件为空");
        }
        if (length > MAX_FILE_SIZE_BYTES) {
            throw new BusinessException("图片大小不能超过 5 MB");
        }
        try {
            BufferedImage decoded = ImageIO.read(sourceFile);
            if (decoded == null) {
                throw new BusinessException("无法解析该文件，请确认是有效的图片");
            }
            long pixels = (long) decoded.getWidth() * decoded.getHeight();
            if (decoded.getWidth() <= 0 || decoded.getHeight() <= 0 || pixels > MAX_PIXELS) {
                throw new BusinessException("图片分辨率过高，请更换较小的图片");
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "解析图片失败: " + sourceFile.getAbsolutePath(), e);
            throw new BusinessException("无法解析该文件，请确认是有效的图片", e);
        }
    }

    private Item itemOrThrow(Long itemId) {
        try {
            Item item = itemDao.findById(itemId);
            if (item == null) {
                throw new BusinessException("物品不存在");
            }
            return item;
        } catch (DaoException e) {
            throw new BusinessException("查询物品失败", e);
        }
    }

    private static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private void deleteFileQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "清理图片文件失败: " + path, e);
        }
    }

    private void deleteFileQuietly(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        Path path = storageDir.resolve(fileName).normalize();
        if (path.startsWith(storageDir)) {
            deleteFileQuietly(path);
        }
    }
}
