package com.lowcarbon.dao.impl;

import com.lowcarbon.config.DatabaseManager;
import com.lowcarbon.dao.FavoriteDao;
import com.lowcarbon.entity.Favorite;
import com.lowcarbon.exception.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 收藏 DAO 的 JDBC 实现。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class FavoriteDaoImpl implements FavoriteDao {

    private static final Logger LOGGER = Logger.getLogger(FavoriteDaoImpl.class.getName());

    // ==================== SQL 常量 ====================

    private static final String SQL_EXISTS =
            "SELECT 1 FROM favorite WHERE user_id = ? AND item_id = ? LIMIT 1";

    private static final String SQL_INSERT =
            "INSERT INTO favorite (user_id, item_id, create_time) VALUES (?, ?, ?)";

    private static final String SQL_DELETE =
            "DELETE FROM favorite WHERE user_id = ? AND item_id = ?";

    private static final String SQL_FIND_ITEM_IDS_BY_USER =
            "SELECT item_id FROM favorite WHERE user_id = ? "
            + "ORDER BY create_time DESC, favorite_id DESC";

    private static final String SQL_COUNT_BY_USER =
            "SELECT COUNT(*) FROM favorite WHERE user_id = ?";

    // ==================== CRUD ====================

    @Override
    public boolean exists(Long userId, Long itemId) {
        if (userId == null || itemId == null) {
            return false;
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXISTS)) {
            ps.setLong(1, userId);
            ps.setLong(2, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "查询收藏状态失败: userId=" + userId + ", itemId=" + itemId, e);
            throw new DaoException("查询收藏状态失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Long insert(Favorite favorite) {
        if (favorite == null) {
            throw new DaoException("新增收藏失败：favorite 为 null");
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, favorite.getUserId());
            ps.setLong(2, favorite.getItemId());
            ps.setLong(3, favorite.getCreateTime());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Long id = keys.getLong(1);
                    favorite.setFavoriteId(id);
                    return id;
                }
            }
            throw new DaoException("插入收藏后未获取到自增 ID");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "新增收藏失败: userId=" + favorite.getUserId()
                    + ", itemId=" + favorite.getItemId(), e);
            throw new DaoException("新增收藏失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(Long userId, Long itemId) {
        if (userId == null || itemId == null) {
            return;
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {
            ps.setLong(1, userId);
            ps.setLong(2, itemId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                LOGGER.log(Level.WARNING, "取消收藏影响行数为 0: userId=" + userId + ", itemId=" + itemId);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "取消收藏失败: userId=" + userId + ", itemId=" + itemId, e);
            throw new DaoException("取消收藏失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Long> findItemIdsByUser(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ITEM_IDS_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("item_id"));
                }
            }
            return ids;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "查询用户收藏列表失败: userId=" + userId, e);
            throw new DaoException("查询收藏列表失败: " + e.getMessage(), e);
        }
    }

    @Override
    public int countByUser(Long userId) {
        if (userId == null) {
            return 0;
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
                return 0;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "统计用户收藏数失败: userId=" + userId, e);
            throw new DaoException("统计收藏数失败: " + e.getMessage(), e);
        }
    }
}
