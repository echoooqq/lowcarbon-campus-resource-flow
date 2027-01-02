package com.lowcarbon.service;

import com.lowcarbon.dao.FavoriteDao;
import com.lowcarbon.dao.ItemDao;
import com.lowcarbon.dao.UserDao;
import com.lowcarbon.entity.Favorite;
import com.lowcarbon.entity.Item;
import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.exception.DaoException;
import com.lowcarbon.factory.DaoFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 物品收藏业务逻辑层（S-05 收藏物品）。
 * <p>
 * 依赖：{@link FavoriteDao}（收藏记录）、{@link UserDao} / {@link ItemDao}（存在性校验与物品解析）。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class FavoriteService {

    private static final Logger LOGGER = Logger.getLogger(FavoriteService.class.getName());

    private final FavoriteDao favoriteDao;
    private final UserDao userDao;
    private final ItemDao itemDao;

    /**
     * 使用默认 DAO 实现构造。
     */
    public FavoriteService() {
        this(DaoFactory.getFavoriteDao(), DaoFactory.getUserDao(), DaoFactory.getItemDao());
    }

    /**
     * 使用指定 DAO 构造（便于单元测试注入 Mock）。
     *
     * @param favoriteDao 收藏 DAO
     * @param userDao     用户 DAO
     * @param itemDao     物品 DAO
     */
    public FavoriteService(FavoriteDao favoriteDao, UserDao userDao, ItemDao itemDao) {
        this.favoriteDao = favoriteDao;
        this.userDao = userDao;
        this.itemDao = itemDao;
    }

    // ==================== 查询 ====================

    /**
     * 判断用户是否已收藏某物品。
     *
     * @param userId 用户 ID
     * @param itemId 物品 ID
     * @return 已收藏返回 true；任一参数为 null 返回 false
     */
    public boolean isFavorited(Long userId, Long itemId) {
        if (userId == null || itemId == null) {
            return false;
        }
        try {
            return favoriteDao.exists(userId, itemId);
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "查询收藏状态失败: userId=" + userId + ", itemId=" + itemId, e);
            throw new BusinessException("查询收藏状态失败", e);
        }
    }

    /**
     * 查询用户收藏的全部物品（按收藏时间倒序；已被删除的物品自动跳过）。
     *
     * @param userId 用户 ID
     * @return 收藏的物品列表；userId 为 null 返回空列表
     */
    public List<Item> listFavorites(Long userId) {
        if (userId == null) {
            return List.of();
        }
        try {
            List<Long> itemIds = favoriteDao.findItemIdsByUser(userId);
            List<Item> items = new ArrayList<>();
            for (Long itemId : itemIds) {
                Item item = itemDao.findById(itemId);
                if (item != null) {
                    items.add(item);
                }
            }
            return items;
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "查询收藏列表失败: userId=" + userId, e);
            throw new BusinessException("获取收藏列表失败", e);
        }
    }

    /**
     * 统计用户收藏数量。
     *
     * @param userId 用户 ID
     * @return 收藏数
     */
    public int countFavorites(Long userId) {
        if (userId == null) {
            return 0;
        }
        try {
            return favoriteDao.countByUser(userId);
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "统计收藏数失败: userId=" + userId, e);
            throw new BusinessException("统计收藏数失败", e);
        }
    }

    // ==================== 收藏 / 取消收藏 ====================

    /**
     * 收藏物品。
     *
     * @param userId 用户 ID
     * @param itemId 物品 ID
     * @throws BusinessException 参数为空、用户或物品不存在、重复收藏时抛出
     */
    public void addFavorite(Long userId, Long itemId) {
        if (userId == null || itemId == null) {
            throw new BusinessException("用户 ID 和物品 ID 不能为空");
        }
        try {
            if (userDao.findById(userId) == null) {
                throw new BusinessException("用户不存在");
            }
            if (itemDao.findById(itemId) == null) {
                throw new BusinessException("物品不存在");
            }
            if (favoriteDao.exists(userId, itemId)) {
                throw new BusinessException("已收藏该物品");
            }
            Favorite favorite = new Favorite(userId, itemId, System.currentTimeMillis());
            favoriteDao.insert(favorite);
            LOGGER.log(Level.INFO, "收藏物品成功: userId={0}, itemId={1}",
                    new Object[]{userId, itemId});
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "收藏物品失败: userId=" + userId + ", itemId=" + itemId, e);
            throw new BusinessException("收藏失败，请稍后再试", e);
        }
    }

    /**
     * 取消收藏。
     *
     * @param userId 用户 ID
     * @param itemId 物品 ID
     * @throws BusinessException 参数为空或尚未收藏时抛出
     */
    public void removeFavorite(Long userId, Long itemId) {
        if (userId == null || itemId == null) {
            throw new BusinessException("用户 ID 和物品 ID 不能为空");
        }
        try {
            if (!favoriteDao.exists(userId, itemId)) {
                throw new BusinessException("尚未收藏该物品");
            }
            favoriteDao.delete(userId, itemId);
            LOGGER.log(Level.INFO, "取消收藏成功: userId={0}, itemId={1}",
                    new Object[]{userId, itemId});
        } catch (DaoException e) {
            LOGGER.log(Level.SEVERE, "取消收藏失败: userId=" + userId + ", itemId=" + itemId, e);
            throw new BusinessException("取消收藏失败，请稍后再试", e);
        }
    }
}
