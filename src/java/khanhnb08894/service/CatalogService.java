package khanhnb08894.service;

import fourSome.model.Brands;
import fourSome.model.Categories;
import fourSome.model.ProductSeries;
import fourSome.model.Users;
import fourSome.url.DBConnect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import khanhnb08894.dao.BrandsDAO;
import khanhnb08894.dao.CategoriesDAO;
import khanhnb08894.dao.ProductSeriesDAO;
import linhhqth08598.service.AuditLogService;

public class CatalogService {
    private BrandsDAO brandsDAO = new BrandsDAO();

    // --- Quản lý Thương hiệu ---
    public List<Brands> getAllBrands() {
        return brandsDAO.getAll();
    }

    public String saveBrand(Brands brand, boolean isEdit, Users adminUser) {
        if (brand.getBrandName() == null || brand.getBrandName().trim().isEmpty()) {
            return "Tên thương hiệu không được để trống!";
        }

        int excludeId = isEdit ? brand.getBrandId() : -1;
        if (brandsDAO.checkNameExist(brand.getBrandName(), excludeId)) {
            return "Tên thương hiệu đã tồn tại!";
        }

        boolean success = isEdit ? brandsDAO.update(brand) : brandsDAO.insert(brand);
        
        if (success) {
            AuditLogService auditLog = new AuditLogService();
            String action = isEdit ? "UPDATE_BRAND" : "INSERT_BRAND";
            auditLog.logAction(adminUser.getUserId(), action, "brands", brand.getBrandId(), 
                "Admin đã " + (isEdit ? "cập nhật" : "thêm mới") + " thương hiệu: " + brand.getBrandName());
            return null;
        }
        return "Lỗi hệ thống khi lưu thương hiệu!";
    }

    public String deleteBrand(int brandId, Users adminUser) {
        if (brandsDAO.softDelete(brandId)) {
            AuditLogService auditLog = new AuditLogService();
            auditLog.logAction(adminUser.getUserId(), "DELETE_BRAND", "brands", brandId, "Admin đã ẩn thương hiệu ID: " + brandId);
            return null;
        }
        return "Lỗi hệ thống khi xóa thương hiệu!";
    }
    
        private CategoriesDAO categoriesDAO = new CategoriesDAO();

    // --- Quản lý Danh mục ---
    public List<Categories> getAllCategories() {
        return categoriesDAO.getAll();
    }

    public String saveCategory(Categories cat, boolean isEdit, Users adminUser) {
        if (cat.getCategoryCode() == null || cat.getCategoryCode().trim().isEmpty()) {
            return "Mã danh mục không được để trống!";
        }
        if (cat.getCategoryName() == null || cat.getCategoryName().trim().isEmpty()) {
            return "Tên danh mục không được để trống!";
        }

        int excludeId = isEdit ? cat.getCategoryId() : -1;
        if (categoriesDAO.checkCodeExist(cat.getCategoryCode(), excludeId)) {
            return "Mã danh mục đã tồn tại!";
        }

        boolean success = isEdit ? categoriesDAO.update(cat) : categoriesDAO.insert(cat);
        
        if (success) {
            AuditLogService auditLog = new AuditLogService();
            String action = isEdit ? "UPDATE_CATEGORY" : "INSERT_CATEGORY";
            auditLog.logAction(adminUser.getUserId(), action, "categories", cat.getCategoryId(), 
                "Admin đã " + (isEdit ? "cập nhật" : "thêm mới") + " danh mục: " + cat.getCategoryName());
            return null;
        }
        return "Lỗi hệ thống khi lưu danh mục!";
    }

    public String deleteCategory(int categoryId, Users adminUser) {
        if (categoriesDAO.softDelete(categoryId)) {
            AuditLogService auditLog = new AuditLogService();
            auditLog.logAction(adminUser.getUserId(), "DELETE_CATEGORY", "categories", categoryId, "Admin đã ẩn danh mục ID: " + categoryId);
            return null;
        }
        return "Lỗi hệ thống khi xóa danh mục!";
    }

    private final ProductSeriesDAO productSeriesDAO = new ProductSeriesDAO();

    public List<ProductSeries> getAllSeries() {
        return productSeriesDAO.getAll();
    }

    /** UC 22: thêm dòng sản phẩm, có kiểm tra hợp lệ và trùng tên trong cùng thương hiệu. Trả null nếu thành công. */
    public String saveSeries(int brandId, String seriesName, Users adminUser) {
        if (brandId <= 0) {
            return "Vui lòng chọn thương hiệu!";
        }
        if (seriesName == null || seriesName.trim().isEmpty()) {
            return "Tên dòng sản phẩm không được để trống!";
        }
        if (seriesName.trim().length() > 100) {
            return "Tên dòng sản phẩm tối đa 100 ký tự!";
        }
        String dup = "SELECT 1 FROM [product_series] WHERE brand_id = ? AND LOWER(series_name) = LOWER(?)";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(dup)) {
            ps.setInt(1, brandId);
            ps.setString(2, seriesName.trim());
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return "Dòng sản phẩm này đã tồn tại trong thương hiệu!";
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Lỗi hệ thống khi kiểm tra dòng sản phẩm!";
        }
        return addSeries(brandId, seriesName, adminUser) ? null : "Lỗi hệ thống khi lưu dòng sản phẩm!";
    }

    public boolean addSeries(int brandId, String seriesName, Users adminUser) {
        if (brandId <= 0 || seriesName == null || seriesName.trim().isEmpty()) {
            return false;
        }
        String sql = "INSERT INTO [product_series] (brand_id, series_name, status) VALUES (?, ?, 'ACTIVE')";
        try (Connection con = DBConnect.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, brandId);
            ps.setString(2, seriesName.trim());
            boolean ok = ps.executeUpdate() > 0;
            if (ok && adminUser != null) {
                new AuditLogService().logAction(adminUser.getUserId(), "INSERT_SERIES", "product_series", 0,
                        "Admin đã thêm dòng sản phẩm: " + seriesName.trim());
            }
            return ok;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
