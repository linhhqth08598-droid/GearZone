package fourSome.url;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnect {

    private static HikariDataSource dataSource;
    private static final ThreadLocal<Connection> TX_CONNECTION = new ThreadLocal<>();

    static {
        try {
            Properties props = new Properties();
            // Đọc cấu hình từ file db.properties nằm ngay dưới Source Packages
            try (InputStream is = DBConnect.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (is == null) {
                    throw new RuntimeException("Không tìm thấy file db.properties!");
                }
                props.load(is);
            }

            String hostname = props.getProperty("db.hostname", "127.0.0.1").trim();
            String port = props.getProperty("db.port", "1433").trim();
            String dbName = props.getProperty("db.dbname", "GearZone").trim();
            String username = props.getProperty("db.username", "sa").trim();
            String password = props.getProperty("db.password", "123").trim();

            String connectionUrl = "jdbc:sqlserver://" + hostname + ":" + port + ";"
                    + "databaseName=" + dbName + ";encrypt=false;trustServerCertificate=true;";

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(connectionUrl);
            config.setUsername(username);
            config.setPassword(password);
            config.setDriverClassName("com.microsoft.sqlserver.jdbc.SQLServerDriver");

            // Cấu hình bể kết nối giúp truy vấn tức thì
            config.setMaximumPoolSize(20);
            config.setMinimumIdle(5);
            config.setConnectionTimeout(15000);
            config.setIdleTimeout(300000);
            config.setMaxLifetime(1200000);

            dataSource = new HikariDataSource(config);
        } catch (Exception e) {
            e.printStackTrace(System.out);
        }
    }

    /*
    // ===== CẤU HÌNH SUPABASE POSTGRESQL TẠM ĐÓNG (GIỮ LẠI ĐỂ ĐỐI CHIẾU) =====
    static {
        try {
            Properties props = new Properties();
            try (InputStream is = DBConnect.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (is != null) {
                    props.load(is);
                }
            }

            String hostname = props.getProperty("supabase.hostname", "").trim();
            String port = props.getProperty("supabase.port", "5432").trim();
            String dbName = props.getProperty("supabase.dbname", "postgres").trim();
            String username = props.getProperty("supabase.username", "postgres").trim();
            String password = props.getProperty("supabase.password", "").trim();

            String connectionUrl = "jdbc:postgresql://" + hostname + ":" + port + "/" + dbName + "?sslmode=require";

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(connectionUrl);
            config.setUsername(username);
            config.setPassword(password);
            config.setDriverClassName("org.postgresql.Driver");

            config.setMaximumPoolSize(15);
            config.setMinimumIdle(3);
            config.setConnectionTimeout(15000);
            config.setIdleTimeout(300000);
            config.setMaxLifetime(1200000);
            config.setKeepaliveTime(60000);

            dataSource = new HikariDataSource(config);
        } catch (Exception e) {
            e.printStackTrace(System.out);
        }
    }
    // ===== HẾT PHẦN SUPABASE TẠM ĐÓNG =====
    */

    public interface TransactionWork<T> {
        T execute() throws Exception;
    }

    public static <T> T inTransaction(TransactionWork<T> work) {
        if (work == null) throw new IllegalArgumentException("Transaction work is required");
        if (TX_CONNECTION.get() != null) {
            try { return work.execute(); }
            catch (RuntimeException e) { throw e; }
            catch (Exception e) { throw new IllegalStateException("Nested database operation failed", e); }
        }
        try (Connection conn = dataSource.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            TX_CONNECTION.set(conn);
            try {
                T result = work.execute();
                conn.commit();
                return result;
            } catch (Throwable failure) {
                try { conn.rollback(); } catch (SQLException rollbackError) { failure.addSuppressed(rollbackError); }
                if (failure instanceof RuntimeException) throw (RuntimeException) failure;
                if (failure instanceof Error) throw (Error) failure;
                throw new IllegalStateException("Database transaction failed", failure);
            } finally {
                TX_CONNECTION.remove();
                try { conn.setAutoCommit(oldAutoCommit); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot open database transaction", e);
        }
    }

    public static Connection getConnection() {
        Connection transactionConnection = TX_CONNECTION.get();
        if (transactionConnection != null) {
            return (Connection) java.lang.reflect.Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {
                        String methodName = method.getName();
                        if ("close".equals(methodName)) return null;
                        if ("isClosed".equals(methodName)) return transactionConnection.isClosed();
                        if ("unwrap".equals(methodName)) {
                            Class<?> type = (Class<?>) args[0];
                            if (type.isInstance(transactionConnection)) return transactionConnection;
                        }
                        if ("isWrapperFor".equals(methodName)) return ((Class<?>) args[0]).isInstance(transactionConnection);
                        try { return method.invoke(transactionConnection, args); }
                        catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
                    });
        }
        try {
            if (dataSource != null) return dataSource.getConnection();
        } catch (SQLException e) { e.printStackTrace(System.out); }
        return null;
    }

    public static void main(String[] args) {
        // Test thử kết nối và đo thời gian lấy connection lần 1 và lần 2
        long t1 = System.currentTimeMillis();
        try (Connection c1 = getConnection()) {
            System.out.println("Lần 1 (Khởi tạo Pool): " + c1 + " -> Mất " + (System.currentTimeMillis() - t1) + "ms");
        } catch (SQLException e) {
            e.printStackTrace();
        }

        long t2 = System.currentTimeMillis();
        try (Connection c2 = getConnection()) {
            System.out.println("Lần 2 (Lấy từ Pool):   " + c2 + " -> Mất " + (System.currentTimeMillis() - t2) + "ms");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void closePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            System.out.println("[DB] Đã đóng HikariCP Connection Pool an toàn.");
        }
    }

}
