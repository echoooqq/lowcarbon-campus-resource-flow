package com.lowcarbon.entity;

import java.util.Objects;

/**
 * 物品收藏实体类，对应数据库 {@code favorite} 表。
 * <p>
 * 字段映射：
 * <ul>
 *   <li>{@code favorite_id} → {@link #favoriteId}</li>
 *   <li>{@code user_id}     → {@link #userId}</li>
 *   <li>{@code item_id}     → {@link #itemId}</li>
 *   <li>{@code create_time} → {@link #createTime}</li>
 * </ul>
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class Favorite {

    /** 收藏记录 ID（主键，自增）。 */
    private Long favoriteId;

    /** 收藏者用户 ID（外键 → user.user_id）。 */
    private Long userId;

    /** 被收藏物品 ID（外键 → item.item_id）。 */
    private Long itemId;

    /** 收藏时间（Unix 毫秒时间戳）。 */
    private long createTime;

    /**
     * 无参构造器。
     */
    public Favorite() {
    }

    /**
     * 新建收藏时使用的构造器（favoriteId 由数据库自增）。
     *
     * @param userId     收藏者用户 ID
     * @param itemId     物品 ID
     * @param createTime 收藏时间（Unix 毫秒时间戳）
     */
    public Favorite(Long userId, Long itemId, long createTime) {
        this.userId = userId;
        this.itemId = itemId;
        this.createTime = createTime;
    }

    /**
     * 全参构造器。
     *
     * @param favoriteId 收藏记录 ID
     * @param userId     收藏者用户 ID
     * @param itemId     物品 ID
     * @param createTime 收藏时间（Unix 毫秒时间戳）
     */
    public Favorite(Long favoriteId, Long userId, Long itemId, long createTime) {
        this.favoriteId = favoriteId;
        this.userId = userId;
        this.itemId = itemId;
        this.createTime = createTime;
    }

    public Long getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(Long favoriteId) {
        this.favoriteId = favoriteId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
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
        if (!(o instanceof Favorite other)) {
            return false;
        }
        return Objects.equals(favoriteId, other.favoriteId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(favoriteId);
    }

    @Override
    public String toString() {
        return "Favorite{"
                + "favoriteId=" + favoriteId
                + ", userId=" + userId
                + ", itemId=" + itemId
                + ", createTime=" + createTime
                + '}';
    }
}
