package com.lowcarbon.dao;

import com.lowcarbon.entity.ItemImage;

/**
 * 物品图片数据访问接口，定义对 {@code item_image} 表的操作。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public interface ItemImageDao {

    /**
     * 按物品 ID 查询图片记录（每个物品最多一张）。
     *
     * @param itemId 物品 ID
     * @return 图片记录；不存在返回 null
     */
    ItemImage findByItemId(Long itemId);

    /**
     * 新增图片记录。
     *
     * @param image 待新增记录（itemId 在库中唯一，imageId 由数据库自增）
     * @return 数据库生成的自增 ID
     */
    Long insert(ItemImage image);

    /**
     * 按物品 ID 更新图片记录。
     *
     * @param image 带更新内容的图片记录（必须已带 itemId）
     */
    void updateByItemId(ItemImage image);

    /**
     * 按物品 ID 删除图片记录。
     *
     * @param itemId 物品 ID
     */
    void deleteByItemId(Long itemId);
}
