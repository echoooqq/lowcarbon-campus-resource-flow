package com.lowcarbon.dao.impl;

import com.lowcarbon.config.DatabaseManager;
import com.lowcarbon.dao.ItemImageDao;
import com.lowcarbon.entity.ItemImage;
import com.lowcarbon.exception.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 物品图片 DAO 的 JDBC 实现。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ItemImageDaoImpl implements ItemImageDao {

    private static final Logger LOGGER = Logger.getLogger(ItemImageDaoImpl.class.getName());

    // ==================== SQL 常量 ====================

    private static final String COLUMNS =
            "image_id, item_id, file_path, original_name, size_bytes, create_time";

    private static final String SQL_FIND_BY_ITEM =
            "SELECT " + COLUMNS + " FROM item_image WHERE item_id = ?";

    private static final String SQL_INSERT =
            "INSERT INTO item_image (item_id, file_path, original_name, size_bytes, create_time) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE_BY_ITEM =
            "UPDATE item_image SET file_path = ?, original_name = ?, size_bytes = ?, create_time = ? "
            + "WHERE item_id = ?";

    private static final String SQL_DELETE_BY_ITEM =
            "DELETE FROM item_image WHERE item_id = ?";

    // ==================== CRUD ====================

    @Override
    public ItemImage findByItemId(Long itemId) {
        if (itemId == null) {
            return null;
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ITEM)) {
            ps.setLong(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return resultSetToImage(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "按物品查询图片失败: itemId=" + itemId, e);
            throw new DaoException("按物品查询图片失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Long insert(ItemImage image) {
        if (image == null || image.getItemId() == null || image.getFilePath() == null) {
            throw new DaoException("新增物品图片失败：参数不完整");
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, image.getItemId());
            ps.setString(2, image.getFilePath());
            ps.setString(3, image.getOriginalName());
            ps.setLong(4, image.getSizeBytes());
            ps.setLong(5, image.getCreateTime());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Long id = keys.getLong(1);
                    image.setImageId(id);
                    return id;
                }
            }
            throw new DaoException("插入物品图片后未获取到自增 ID");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "新增物品图片失败: itemId=" + image.getItemId(), e);
            throw new DaoException("新增物品图片失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateByItemId(ItemImage image) {
        if (image == null || image.getItemId() == null) {
            throw new DaoException("更新物品图片失败：itemId 为 null");
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_BY_ITEM)) {
            ps.setString(1, image.getFilePath());
            ps.setString(2, image.getOriginalName());
            ps.setLong(3, image.getSizeBytes());
            ps.setLong(4, image.getCreateTime());
            ps.setLong(5, image.getItemId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                LOGGER.log(Level.WARNING, "更新物品图片影响行数为 0: itemId=" + image.getItemId());
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "更新物品图片失败: itemId=" + image.getItemId(), e);
            throw new DaoException("更新物品图片失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteByItemId(Long itemId) {
        if (itemId == null) {
            return;
        }
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE_BY_ITEM)) {
            ps.setLong(1, itemId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                LOGGER.log(Level.WARNING, "删除物品图片影响行数为 0: itemId=" + itemId);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "删除物品图片失败: itemId=" + itemId, e);
            throw new DaoException("删除物品图片失败: " + e.getMessage(), e);
        }
    }

    // ==================== ResultSet → Entity ====================

    private ItemImage resultSetToImage(ResultSet rs) throws SQLException {
        return new ItemImage(
                rs.getLong("image_id"),
                rs.getLong("item_id"),
                rs.getString("file_path"),
                rs.getString("original_name"),
                rs.getLong("size_bytes"),
                rs.getLong("create_time"));
    }
}
