package com.lowcarbon.gui.ui;

import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.User;
import java.awt.image.BufferedImage;

/**
 * 后台准备的卡片视图数据，界面绘制时无需访问数据库或解码图片。
 * @param item 物品 @param publisher 发布者 @param category 分类 @param image 图片，可为空
 * @param favorited 当前用户是否收藏
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public record ItemViewData(Item item, User publisher, String category, BufferedImage image, boolean favorited) {
    /** 返回更新收藏状态后的视图。 @param value 收藏状态 @return 新视图 */
    public ItemViewData withFavorite(boolean value) {
        return new ItemViewData(item, publisher, category, image, value);
    }
}
