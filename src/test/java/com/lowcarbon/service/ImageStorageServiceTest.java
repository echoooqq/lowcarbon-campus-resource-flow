package com.lowcarbon.service;

import com.lowcarbon.dao.ItemDao;
import com.lowcarbon.dao.ItemImageDao;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemImage;
import com.lowcarbon.entity.ItemStatus;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.exception.BusinessException;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * ImageStorageService 单元测试（Fake DAO + 临时目录，真实 Thumbnailator 压缩）。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ImageStorageServiceTest {

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private ImageStorageService service;
    private FakeItemImageDao fakeImageDao;
    private FakeItemDao fakeItemDao;
    private File storageDir;
    private File sourceDir;

    private Long ownerId;
    private Long otherUserId;
    private Long itemId;
    private Long otherItemId;

    @Before
    public void setUp() throws IOException {
        storageDir = temp.newFolder("images");
        sourceDir = temp.newFolder("source");
        fakeImageDao = new FakeItemImageDao();
        fakeItemDao = new FakeItemDao();
        service = new ImageStorageService(fakeImageDao, fakeItemDao, storageDir.toPath());

        ownerId = 1L;
        otherUserId = 2L;
        itemId = fakeItemDao.insert(newItem(ownerId, "教材"));
        otherItemId = fakeItemDao.insert(newItem(otherUserId, "台灯"));
    }

    @After
    public void tearDown() {
        System.clearProperty(ImageStorageService.PROPERTY_IMAGE_DIR);
    }

    private static Item newItem(Long publisherId, String name) {
        Item item = new Item(publisherId, name, 1L, null, 10.0, TradeType.SELL);
        item.setStatus(ItemStatus.ON_SALE);
        item.setPublishTime(System.currentTimeMillis());
        return item;
    }

    private File createImage(String fileName, int width, int height, String format) throws IOException {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(40, 160, 90));
        g.fillRect(0, 0, width, height);
        g.setColor(Color.WHITE);
        g.drawString("lowcarbon", 18, 30);
        g.dispose();
        File file = new File(sourceDir, fileName);
        ImageIO.write(img, format, file);
        return file;
    }

    // ==================== 保存 ====================

    @Test
    public void testSaveJpg_CompressedToMaxDimension() throws IOException {
        File source = createImage("photo.jpg", 1600, 1200, "jpg");

        ItemImage saved = service.saveItemImage(itemId, ownerId, source);

        assertNotNull(saved.getImageId());
        assertEquals(itemId, saved.getItemId());
        assertEquals("photo.jpg", saved.getOriginalName());
        assertTrue(saved.getFilePath().endsWith(".jpg"));
        assertTrue(saved.getSizeBytes() > 0);
        assertTrue(saved.getCreateTime() > 0);
        assertEquals(saved.getImageId(), fakeImageDao.findByItemId(itemId).getImageId());

        File stored = service.resolveImageFile(saved);
        assertNotNull(stored);
        assertTrue(stored.isFile());
        assertEquals(saved.getSizeBytes(), stored.length());
        BufferedImage result = ImageIO.read(stored);
        assertNotNull(result);
        assertTrue("最长边应压缩到不超过 800", result.getWidth() <= 800 && result.getHeight() <= 800);
        assertEquals(800, result.getWidth());
        assertEquals(600, result.getHeight());
    }

    @Test
    public void testSavePng_KeepsPngFormat() throws IOException {
        File source = createImage("logo.png", 500, 400, "png");

        ItemImage saved = service.saveItemImage(itemId, ownerId, source);

        assertTrue(saved.getFilePath().endsWith(".png"));
        File stored = service.resolveImageFile(saved);
        assertNotNull(stored);
        BufferedImage result = ImageIO.read(stored);
        assertNotNull(result);
        assertTrue(result.getWidth() <= 800 && result.getHeight() <= 800);
    }

    @Test
    public void testSave_ReplaceDeletesOldFile() throws IOException {
        File first = createImage("first.jpg", 300, 200, "jpg");
        File second = createImage("second.jpg", 300, 200, "jpg");

        ItemImage saved1 = service.saveItemImage(itemId, ownerId, first);
        File file1 = service.resolveImageFile(saved1);
        assertNotNull(file1);

        ItemImage saved2 = service.saveItemImage(itemId, ownerId, second);
        File file2 = service.resolveImageFile(saved2);

        assertNotEquals(saved1.getFilePath(), saved2.getFilePath());
        assertFalse("旧图片文件应被清理", file1.exists());
        assertNotNull(file2);
        assertTrue(file2.exists());
        assertEquals(saved2.getImageId(), fakeImageDao.findByItemId(itemId).getImageId());
        assertEquals("second.jpg", fakeImageDao.findByItemId(itemId).getOriginalName());
    }

    @Test
    public void testSave_UnsupportedExtensionRejected() throws IOException {
        File txt = temp.newFile("doc.txt");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, ownerId, txt));
        assertTrue(ex.getMessage().contains("仅支持"));
    }

    @Test
    public void testSave_FakeImageRejected() throws IOException {
        File fake = new File(sourceDir, "fake.jpg");
        Files.writeString(fake.toPath(), "this is not an image");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, ownerId, fake));
        assertTrue(ex.getMessage().contains("无法解析"));
    }

    @Test
    public void testSave_EmptyFileRejected() throws IOException {
        File empty = new File(sourceDir, "empty.jpg");
        assertTrue(empty.createNewFile());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, ownerId, empty));
        assertTrue(ex.getMessage().contains("为空"));
    }

    @Test
    public void testSave_TooLargeRejected() throws IOException {
        File big = new File(sourceDir, "big.jpg");
        byte[] bytes = new byte[(int) ImageStorageService.MAX_FILE_SIZE_BYTES + 1];
        Files.write(big.toPath(), bytes);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, ownerId, big));
        assertTrue(ex.getMessage().contains("5 MB"));
        assertTrue(fakeImageDao.store.isEmpty());
    }

    @Test
    public void testSave_MissingSourceFileRejected() {
        File missing = new File(sourceDir, "missing.jpg");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, ownerId, missing));
        assertTrue(ex.getMessage().contains("不存在"));
    }

    @Test
    public void testSave_NotOwnerRejected() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(itemId, otherUserId, source));
        assertTrue(ex.getMessage().contains("只能管理自己发布的物品的图片"));
    }

    @Test
    public void testSave_ItemNotExist() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.saveItemImage(99999L, ownerId, source));
        assertTrue(ex.getMessage().contains("物品不存在"));
    }

    @Test
    public void testSave_NullArgs() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");
        assertThrows(BusinessException.class, () -> service.saveItemImage(null, ownerId, source));
        assertThrows(BusinessException.class, () -> service.saveItemImage(itemId, null, source));
        assertThrows(BusinessException.class, () -> service.saveItemImage(itemId, ownerId, null));
    }

    // ==================== 查询 ====================

    @Test
    public void testFindByItemId_NoImage() {
        assertNull(service.findByItemId(itemId));
        assertNull(service.findByItemId(null));
        assertNull(service.resolveImageFile(null));
    }

    @Test
    public void testResolveImageFile_MissingFileReturnsNull() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");
        ItemImage saved = service.saveItemImage(itemId, ownerId, source);
        File stored = service.resolveImageFile(saved);
        assertNotNull(stored);
        assertTrue(stored.delete());

        assertNull(service.resolveImageFile(saved));
    }

    // ==================== 删除 ====================

    @Test
    public void testDelete_Success() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");
        ItemImage saved = service.saveItemImage(itemId, ownerId, source);
        File stored = service.resolveImageFile(saved);
        assertNotNull(stored);

        service.deleteItemImage(itemId, ownerId);

        assertNull(fakeImageDao.findByItemId(itemId));
        assertFalse("本地图片文件应被删除", stored.exists());
    }

    @Test
    public void testDelete_NoImageRejected() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteItemImage(itemId, ownerId));
        assertTrue(ex.getMessage().contains("暂无图片"));
    }

    @Test
    public void testDelete_NotOwnerRejected() throws IOException {
        File source = createImage("photo.jpg", 100, 100, "jpg");
        service.saveItemImage(itemId, ownerId, source);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteItemImage(itemId, otherUserId));
        assertTrue(ex.getMessage().contains("只能管理自己发布的物品的图片"));
        assertNotNull(fakeImageDao.findByItemId(itemId));
    }

    @Test
    public void testDelete_ItemNotExist() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.deleteItemImage(99999L, ownerId));
        assertTrue(ex.getMessage().contains("物品不存在"));
    }

    // ==================== 默认存储目录 ====================

    @Test
    public void testDefaultConstructor_ReadsSystemProperty() throws IOException {
        File customDir = temp.newFolder("custom-images");
        System.setProperty(ImageStorageService.PROPERTY_IMAGE_DIR, customDir.getAbsolutePath());
        ImageStorageService customService = new ImageStorageService(fakeImageDao, fakeItemDao);
        File source = createImage("photo.jpg", 120, 90, "jpg");

        ItemImage saved = customService.saveItemImage(otherItemId, otherUserId, source);

        File stored = customService.resolveImageFile(saved);
        assertNotNull(stored);
        assertEquals(customDir.getCanonicalFile(), stored.getCanonicalFile().getParentFile());
    }

    // ==================== Fake DAO ====================

    private static class FakeItemImageDao implements ItemImageDao {
        final Map<Long, ItemImage> store = new HashMap<>();
        private long nextId = 1;

        @Override
        public ItemImage findByItemId(Long itemId) {
            return itemId == null ? null : store.get(itemId);
        }

        @Override
        public Long insert(ItemImage image) {
            Long id = nextId++;
            image.setImageId(id);
            store.put(image.getItemId(), image);
            return id;
        }

        @Override
        public void updateByItemId(ItemImage image) {
            store.put(image.getItemId(), image);
        }

        @Override
        public void deleteByItemId(Long itemId) {
            store.remove(itemId);
        }
    }

    private static class FakeItemDao implements ItemDao {
        private final Map<Long, Item> store = new HashMap<>();
        private long nextId = 1;

        @Override public Item findById(Long id) { return id == null ? null : store.get(id); }
        @Override public List<Item> findAll() { return new ArrayList<>(store.values()); }
        @Override public List<Item> findByPublisherId(Long pid) { return new ArrayList<>(); }
        @Override public List<Item> findByCategoryId(Long cid) { return new ArrayList<>(); }
        @Override public List<Item> findByStatus(ItemStatus s) { return new ArrayList<>(); }
        @Override public List<Item> findByKeyword(String kw) { return new ArrayList<>(); }
        @Override public Long insert(Item i) { Long id = nextId++; i.setItemId(id); store.put(id, i); return id; }
        @Override public void update(Item i) { if (i.getItemId() != null) store.put(i.getItemId(), i); }
        @Override public void delete(Long id) { store.remove(id); }
        @Override public List<Item> findByPriceRange(double a, double b) { return new ArrayList<>(); }
        @Override public List<Item> search(String k, Long c, double a, double b, ItemStatus s) {
            return new ArrayList<>();
        }
        @Override public void updateStatus(Long id, ItemStatus s) {
            Item it = store.get(id);
            if (it != null) it.setStatus(s);
        }
        @Override public int count() { return store.size(); }
    }
}
