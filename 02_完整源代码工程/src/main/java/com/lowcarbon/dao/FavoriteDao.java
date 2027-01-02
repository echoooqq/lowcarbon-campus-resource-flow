package com.lowcarbon.dao;

import com.lowcarbon.entity.Favorite;

import java.util.List;

/**
 * 物品收藏数据访问接口，定义对 {@code favorite} 表的操作。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public interface FavoriteDao {

    /**
     * 判断某用户是否已收藏某物品。
     *
     * @param userId 用户 ID
     * @param itemId 物品 ID
     * @return 已收藏返回 true；参数为 null 或未收藏返回 false
     */
    boolean exists(Long userId, Long itemId);

    /**
     * 新增一条收藏记录。
     *
     * @param favorite 待新增收藏（favoriteId 由数据库自增）
     * @return 数据库生成的自增 ID
     */
    Long insert(Favorite favorite);

    /**
     * 删除指定用户对指定物品的收藏。
     *
     * @param userId 用户 ID
     * @param itemId 物品 ID
     */
    void delete(Long userId, Long itemId);

    /**
     * 查询某用户收藏的全部物品 ID（按收藏时间倒序）。
     *
     * @param userId 用户 ID
     * @return 物品 ID 列表；参数为 null 返回空列表
     */
    List<Long> findItemIdsByUser(Long userId);

    /**
     * 统计某用户的收藏数量。
     *
     * @param userId 用户 ID
     * @return 收藏数；参数为 null 返回 0
     */
    int countByUser(Long userId);
}
