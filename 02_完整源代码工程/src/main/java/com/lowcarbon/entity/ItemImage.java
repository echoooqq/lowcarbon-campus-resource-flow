package com.lowcarbon.entity;

import java.util.Objects;

/**
 * 物品图片实体类，对应数据库 {@code item_image} 表。
 * <p>
 * 图片文件本身存放于本地存储目录（默认 {@code images/items/}），
 * {@link #filePath} 仅记录相对于存储目录的文件名；每个物品最多一张图片。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ItemImage {

    /** 图片记录 ID（主键，自增）。 */
    private Long imageId;

    /** 所属物品 ID（唯一，外键 → item.item_id）。 */
    private Long itemId;

    /** 相对于图片存储目录的文件名（如 {@code 3f2a...c1.jpg}）。 */
    private String filePath;

    /** 用户选择图片时的原始文件名（仅用于展示）。 */
    private String originalName;

    /** 压缩后图片文件的字节数。 */
    private long sizeBytes;

    /** 创建时间（Unix 毫秒时间戳）。 */
    private long createTime;

    /**
     * 无参构造器。
     */
    public ItemImage() {
    }

    /**
     * 新建图片记录时使用的构造器（imageId 由数据库自增）。
     *
     * @param itemId       物品 ID
     * @param filePath     相对文件名
     * @param originalName 原始文件名
     * @param sizeBytes    文件字节数
     * @param createTime   创建时间（Unix 毫秒时间戳）
     */
    public ItemImage(Long itemId, String filePath, String originalName, long sizeBytes, long createTime) {
        this.itemId = itemId;
        this.filePath = filePath;
        this.originalName = originalName;
        this.sizeBytes = sizeBytes;
        this.createTime = createTime;
    }

    /**
     * 全参构造器。
     *
     * @param imageId      图片记录 ID
     * @param itemId       物品 ID
     * @param filePath     相对文件名
     * @param originalName 原始文件名
     * @param sizeBytes    文件字节数
     * @param createTime   创建时间（Unix 毫秒时间戳）
     */
    public ItemImage(Long imageId, Long itemId, String filePath, String originalName,
                     long sizeBytes, long createTime) {
        this.imageId = imageId;
        this.itemId = itemId;
        this.filePath = filePath;
        this.originalName = originalName;
        this.sizeBytes = sizeBytes;
        this.createTime = createTime;
    }

    public Long getImageId() {
        return imageId;
    }

    public void setImageId(Long imageId) {
        this.imageId = imageId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(long createTime) {
        this.createTime = createTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ItemImage other)) {
            return false;
        }
        return Objects.equals(imageId, other.imageId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(imageId);
    }

    @Override
    public String toString() {
        return "ItemImage{"
                + "imageId=" + imageId
                + ", itemId=" + itemId
                + ", filePath='" + filePath + '\''
                + ", originalName='" + originalName + '\''
                + ", sizeBytes=" + sizeBytes
                + '}';
    }
}
