package ecowarrior.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * File: DatabaseConnection.java — Kelas DatabaseConnection.
 * Peran: Infrastruktur Model — penyedia koneksi JDBC.
 *
 * Memilih URL, pengguna, dan password JDBC dari environment variable, file lokal,
 * atau default, sesuai prioritas per pengaturan. AchievementModel memakai koneksi
 * ini untuk menjalankan query; DatabaseConnection tidak mengatur data leaderboard.
 */
public class DatabaseConnection {
    private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/dbecowarrior?useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String CONFIG_PATH = "config/db.properties";
    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";
    private static final String DRIVER_JAR_PATH = "lib/mysql-connector-j.jar";

    private static boolean driverLoaded = false;

    private final String url;
    private final String user;
    private final String password;

    /**
     * Menentukan URL, pengguna, dan kata sandi tanpa membuka koneksi.
     * Setiap pengaturan memakai environment variable nonkosong, lalu file properti, lalu nilai bawaan.
     */
    public DatabaseConnection() {
        Properties props = loadProperties();

        this.url = resolveConfig(props, "db.url", "ECOWARRIOR_DB_URL", DEFAULT_URL);
        this.user = resolveConfig(props, "db.user", "ECOWARRIOR_DB_USER", DEFAULT_USER);
        this.password = resolveConfig(props, "db.password", "ECOWARRIOR_DB_PASSWORD", DEFAULT_PASSWORD);
    }

    /**
     * Membuka koneksi baru ke database dbecowarrior.
     * Pemanggil wajib menutup koneksi menggunakan try-with-resources.
     */
    public Connection getConnection() throws SQLException {
        ensureDriverLoaded();

        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Gagal terhubung ke database: " + url, e);
            throw e;
        }
    }

    // Gunakan driver pada classpath terlebih dahulu. DriverShim hanya diperlukan bila JAR dimuat terpisah.
    private synchronized void ensureDriverLoaded() throws SQLException {
        if (driverLoaded) {
            return;
        }
        try {
            Class.forName(DRIVER_CLASS);
            driverLoaded = true;
            return;
        } catch (ClassNotFoundException ignored) {
            // Fallback: muat driver langsung dari lib/mysql-connector-j.jar jika IDE belum
            // memuat classpath.
        }

        File jarFile = new File(DRIVER_JAR_PATH);
        if (!jarFile.exists()) {
            LOGGER.log(Level.SEVERE, "Driver MySQL Connector/J tidak ditemukan di classpath maupun " + DRIVER_JAR_PATH);
            throw new SQLException("Driver database MySQL Connector/J tidak ditemukan.");
        }

        try {
            URLClassLoader loader = new URLClassLoader(new URL[] { jarFile.toURI().toURL() },
                    DatabaseConnection.class.getClassLoader());
            Driver driver = (Driver) Class.forName(DRIVER_CLASS, true, loader).getDeclaredConstructor().newInstance();
            DriverManager.registerDriver(new DriverShim(driver));
            driverLoaded = true;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Gagal memuat driver MySQL Connector/J dari " + DRIVER_JAR_PATH, e);
            throw new SQLException("Driver database MySQL Connector/J tidak ditemukan.", e);
        }
    }

    /**
     * Pembungkus Driver agar DriverManager menerima instance Driver yang dimuat
     * melalui URLClassLoader saat IDE dijalankan tanpa argumen -cp.
     */
    private static class DriverShim implements Driver {
        private final Driver driver;

        DriverShim(Driver driver) {
            this.driver = driver;
        }

        @Override
        public Connection connect(String u, Properties p) throws SQLException {
            return driver.connect(u, p);
        }

        @Override
        public boolean acceptsURL(String u) throws SQLException {
            return driver.acceptsURL(u);
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String u, Properties p) throws SQLException {
            return driver.getPropertyInfo(u, p);
        }

        @Override
        public int getMajorVersion() {
            return driver.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return driver.getMinorVersion();
        }

        @Override
        public boolean jdbcCompliant() {
            return driver.jdbcCompliant();
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            return driver.getParentLogger();
        }
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream input = new FileInputStream(CONFIG_PATH)) {
            props.load(input);
        } catch (IOException ignored) {
            // File config/db.properties bersifat opsional; jika tidak ada, gunakan env/default.
        }
        return props;
    }

    private String resolveConfig(Properties props, String propKey, String envKey, String defaultValue) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            return envValue;
        }
        String propValue = props.getProperty(propKey);
        if (propValue != null) {
            return propValue;
        }
        return defaultValue;
    }
}
