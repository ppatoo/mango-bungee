/*
 * Decompiled with CFR 0.152.
 */
package dev.flinux.mango.storage;

import dev.flinux.mango.HistoryManager;
import dev.flinux.mango.storage.HistoryStorage;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SqlStorage
implements HistoryStorage {
    private final Logger logger;
    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final String tableName;
    private final boolean isMysql;
    private Connection connection;

    public SqlStorage(Logger logger, String dbFilePath) {
        this.logger = logger;
        this.jdbcUrl = "jdbc:sqlite:" + dbFilePath;
        this.username = null;
        this.password = null;
        this.tableName = "mango_history";
        this.isMysql = false;
    }

    public SqlStorage(Logger logger, String host, int port, String database, String username, String password, String tablePrefix) {
        this.logger = logger;
        this.jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&allowPublicKeyRetrieval=true&autoReconnect=true";
        this.username = username;
        this.password = password;
        this.tableName = tablePrefix + "history";
        this.isMysql = true;
    }

    @Override
    public void init() {
        try {
            if (this.isMysql) {
                try {
                    Class.forName("com.mysql.cj.jdbc.Driver");
                }
                catch (ClassNotFoundException e) {
                    Class.forName("com.mysql.jdbc.Driver");
                }
            } else {
                Class.forName("org.sqlite.JDBC");
            }
            this.openConnection();
            this.createTable();
            this.migrateColumns();
            this.logger.info("[Mango] SQL storage initialized successfully (" + (this.isMysql ? "MySQL" : "SQLite") + ")");
        }
        catch (Exception e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to initialize SQL storage!", e);
        }
    }

    private void openConnection() throws SQLException {
        if (this.connection != null) {
            if (!this.connection.isClosed()) {
                try {
                    if (this.connection.isValid(2)) {
                        return;
                    }
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
                try {
                    this.connection.close();
                }
                catch (SQLException sQLException) {
                    // empty catch block
                }
            }
            this.connection = null;
        }
        if (this.isMysql) {
            this.connection = DriverManager.getConnection(this.jdbcUrl, this.username, this.password);
            this.logger.info("[Mango] MySQL connection established.");
        } else {
            this.connection = DriverManager.getConnection(this.jdbcUrl);
            try (Statement stmt = this.connection.createStatement();){
                stmt.execute("PRAGMA journal_mode=WAL");
            }
        }
    }

    private Connection getConnection() throws SQLException {
        if (this.connection == null || this.connection.isClosed()) {
            this.openConnection();
        } else if (this.isMysql) {
            try {
                if (!this.connection.isValid(3)) {
                    this.logger.warning("[Mango] MySQL connection lost, reconnecting...");
                    this.openConnection();
                }
            }
            catch (SQLException e) {
                this.logger.warning("[Mango] MySQL connection check failed, reconnecting...");
                this.openConnection();
            }
        }
        return this.connection;
    }

    private void createTable() throws SQLException {
        String sql = this.isMysql ? "CREATE TABLE IF NOT EXISTS " + this.tableName + " (id BIGINT NOT NULL AUTO_INCREMENT, player_name VARCHAR(64) NOT NULL, brand VARCHAR(255), version VARCHAR(255), origin VARCHAR(512), last_login VARCHAR(32) NOT NULL, first_join VARCHAR(32), country VARCHAR(64), blocked BOOLEAN NOT NULL DEFAULT FALSE, block_reason VARCHAR(255), PRIMARY KEY (id), INDEX idx_player (player_name), INDEX idx_brand (brand)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4" : "CREATE TABLE IF NOT EXISTS " + this.tableName + " (id INTEGER PRIMARY KEY AUTOINCREMENT, player_name TEXT NOT NULL, brand TEXT, version TEXT, origin TEXT, last_login TEXT NOT NULL, first_join TEXT, country TEXT, blocked INTEGER NOT NULL DEFAULT 0, block_reason TEXT)";
        try (Statement stmt = this.getConnection().createStatement();){
            stmt.execute(sql);
        }
        if (!this.isMysql) {
            stmt = this.getConnection().createStatement();
            try {
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_player ON " + this.tableName + " (player_name)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_brand ON " + this.tableName + " (brand)");
            }
            finally {
                if (stmt != null) {
                    stmt.close();
                }
            }
        }
    }

    private void migrateColumns() {
        String[] columns;
        for (String colDef : columns = new String[]{"first_join VARCHAR(32)", "country VARCHAR(64)"}) {
            String colName = colDef.split(" ")[0];
            try {
                if (this.columnExists(colName)) continue;
                this.logger.info("[Mango] Adding missing column '" + colName + "' to " + this.tableName);
                try (Statement stmt = this.getConnection().createStatement();){
                    stmt.execute("ALTER TABLE " + this.tableName + " ADD COLUMN " + colDef);
                }
            }
            catch (SQLException e) {
                this.logger.warning("[Mango] Failed to check/add column '" + colName + "': " + e.getMessage());
            }
        }
    }

    private boolean columnExists(String columnName) throws SQLException {
        DatabaseMetaData metaData = this.getConnection().getMetaData();
        try (ResultSet rs = metaData.getColumns(null, null, this.tableName, null);){
            while (rs.next()) {
                if (!rs.getString("COLUMN_NAME").equalsIgnoreCase(columnName)) continue;
                boolean bl = true;
                return bl;
            }
        }
        return false;
    }

    @Override
    public void close() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.WARNING, "[Mango] Failed to close SQL connection", e);
        }
    }

    @Override
    public void saveEntry(String playerName, HistoryManager.HistoryEntry entry) {
        String sql = "INSERT INTO " + this.tableName + " (player_name, brand, version, origin, last_login, first_join, country, blocked, block_reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, playerName.toLowerCase());
            ps.setString(2, entry.getBrand());
            ps.setString(3, entry.getVersion());
            ps.setString(4, entry.getOrigin());
            ps.setString(5, entry.getLastLogin());
            ps.setString(6, entry.getFirstJoin());
            ps.setString(7, entry.getCountry());
            ps.setBoolean(8, entry.isBlocked());
            ps.setString(9, entry.getBlockReason());
            ps.executeUpdate();
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to save history entry!", e);
        }
    }

    @Override
    public void updateEntry(String playerName, HistoryManager.HistoryEntry oldEntry, HistoryManager.HistoryEntry updatedEntry) {
        String sql = "UPDATE " + this.tableName + " SET last_login = ?, version = ? WHERE player_name = ? AND blocked = 0 AND " + this.coalesceEquals("brand", oldEntry.getBrand()) + " AND " + this.coalesceEquals("origin", oldEntry.getOrigin());
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, updatedEntry.getLastLogin());
            ps.setString(2, updatedEntry.getVersion());
            ps.setString(3, playerName.toLowerCase());
            ps.executeUpdate();
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to update history entry!", e);
        }
    }

    private String coalesceEquals(String column, String value) {
        if (value == null) {
            return column + " IS NULL";
        }
        return "LOWER(" + column + ") = LOWER(" + this.quote(value) + ")";
    }

    private String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    @Override
    public List<HistoryManager.HistoryEntry> getHistory(String playerName) {
        String sql = "SELECT brand, version, origin, last_login, first_join, country, blocked, block_reason FROM " + this.tableName + " WHERE player_name = ? ORDER BY id DESC";
        ArrayList<HistoryManager.HistoryEntry> entries = new ArrayList<HistoryManager.HistoryEntry>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, playerName.toLowerCase());
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    entries.add(this.fromResultSet(rs));
                }
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to get history!", e);
        }
        return entries;
    }

    @Override
    public List<HistoryManager.HistoryEntry> getPage(String playerName, int page, int pageSize) {
        String sql = "SELECT brand, version, origin, last_login, first_join, country, blocked, block_reason FROM " + this.tableName + " WHERE player_name = ? ORDER BY id DESC LIMIT ? OFFSET ?";
        ArrayList<HistoryManager.HistoryEntry> entries = new ArrayList<HistoryManager.HistoryEntry>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, playerName.toLowerCase());
            ps.setInt(2, pageSize);
            ps.setInt(3, (page - 1) * pageSize);
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    entries.add(this.fromResultSet(rs));
                }
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to get history page!", e);
        }
        return entries;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    @Override
    public int getTotalEntries(String playerName) {
        String sql = "SELECT COUNT(*) FROM " + this.tableName + " WHERE player_name = ?";
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, playerName.toLowerCase());
            try (ResultSet rs = ps.executeQuery();){
                if (!rs.next()) return 0;
                int n = rs.getInt(1);
                return n;
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to count entries!", e);
        }
        return 0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    @Override
    public int getTotalUniquePlayers() {
        String sql = "SELECT COUNT(DISTINCT player_name) FROM " + this.tableName;
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery();){
            if (!rs.next()) return 0;
            int n = rs.getInt(1);
            return n;
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to count unique players!", e);
        }
        return 0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    @Override
    public int getTotalBlockedAttempts() {
        String sql = "SELECT COUNT(*) FROM " + this.tableName + " WHERE blocked = " + (this.isMysql ? "TRUE" : "1");
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery();){
            if (!rs.next()) return 0;
            int n = rs.getInt(1);
            return n;
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to count blocked attempts!", e);
        }
        return 0;
    }

    @Override
    public Map<String, Integer> getBrandPopularity() {
        String sql = "SELECT brand, COUNT(*) as cnt FROM " + this.tableName + " WHERE blocked = " + (this.isMysql ? "FALSE" : "0") + " AND brand IS NOT NULL GROUP BY brand ORDER BY cnt DESC";
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<String, Integer>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery();){
            while (rs.next()) {
                counts.put(rs.getString("brand"), rs.getInt("cnt"));
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to get brand popularity!", e);
        }
        return counts;
    }

    @Override
    public Map<String, Integer> getCountryDistribution() {
        String sql = "SELECT country, COUNT(*) as cnt FROM " + this.tableName + " WHERE blocked = " + (this.isMysql ? "FALSE" : "0") + " AND country IS NOT NULL AND country != '??' GROUP BY country ORDER BY cnt DESC";
        LinkedHashMap<String, Integer> counts = new LinkedHashMap<String, Integer>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery();){
            while (rs.next()) {
                counts.put(rs.getString("country"), rs.getInt("cnt"));
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to get country distribution!", e);
        }
        return counts;
    }

    @Override
    public Map<String, List<HistoryManager.HistoryEntry>> searchByBrand(String query) {
        String sql = "SELECT player_name, brand, version, origin, last_login, first_join, country, blocked, block_reason FROM " + this.tableName + " WHERE blocked = " + (this.isMysql ? "FALSE" : "0") + " AND brand IS NOT NULL AND LOWER(brand) LIKE ? ORDER BY id DESC";
        LinkedHashMap<String, List<HistoryManager.HistoryEntry>> results = new LinkedHashMap<String, List<HistoryManager.HistoryEntry>>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, "%" + query.toLowerCase() + "%");
            try (ResultSet rs = ps.executeQuery();){
                while (rs.next()) {
                    String player = rs.getString("player_name");
                    results.computeIfAbsent(player, k -> new ArrayList()).add(this.fromResultSet(rs));
                }
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to search by brand!", e);
        }
        return results;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public HistoryManager.HistoryEntry findMatchingLogin(String playerName, String brand, String origin) {
        String sql = "SELECT brand, version, origin, last_login, first_join, country, blocked, block_reason FROM " + this.tableName + " WHERE player_name = ? AND blocked = " + (this.isMysql ? "FALSE" : "0") + " AND " + this.coalesceEquals("brand", brand) + " AND " + this.coalesceEquals("origin", origin) + " LIMIT 1";
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);){
            ps.setString(1, playerName.toLowerCase());
            try (ResultSet rs = ps.executeQuery();){
                if (!rs.next()) return null;
                HistoryManager.HistoryEntry historyEntry = this.fromResultSet(rs);
                return historyEntry;
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to find matching login!", e);
        }
        return null;
    }

    public void bulkInsert(Map<String, List<HistoryManager.HistoryEntry>> allHistory) {
        String sql = "INSERT INTO " + this.tableName + " (player_name, brand, version, origin, last_login, first_join, country, blocked, block_reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            Connection conn = this.getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql);){
                for (Map.Entry<String, List<HistoryManager.HistoryEntry>> playerEntry : allHistory.entrySet()) {
                    String player = playerEntry.getKey();
                    for (HistoryManager.HistoryEntry entry : playerEntry.getValue()) {
                        ps.setString(1, player);
                        ps.setString(2, entry.getBrand());
                        ps.setString(3, entry.getVersion());
                        ps.setString(4, entry.getOrigin());
                        ps.setString(5, entry.getLastLogin());
                        ps.setString(6, entry.getFirstJoin());
                        ps.setString(7, entry.getCountry());
                        ps.setBoolean(8, entry.isBlocked());
                        ps.setString(9, entry.getBlockReason());
                        ps.addBatch();
                    }
                }
                ps.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to bulk insert history!", e);
        }
    }

    @Override
    public Map<String, List<HistoryManager.HistoryEntry>> getAllHistory() {
        String sql = "SELECT player_name, brand, version, origin, last_login, first_join, country, blocked, block_reason FROM " + this.tableName + " ORDER BY id DESC";
        LinkedHashMap<String, List<HistoryManager.HistoryEntry>> all = new LinkedHashMap<String, List<HistoryManager.HistoryEntry>>();
        try (PreparedStatement ps = this.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery();){
            while (rs.next()) {
                String player = rs.getString("player_name");
                all.computeIfAbsent(player, k -> new ArrayList()).add(this.fromResultSet(rs));
            }
        }
        catch (SQLException e) {
            this.logger.log(Level.SEVERE, "[Mango] Failed to export all history!", e);
        }
        return all;
    }

    private HistoryManager.HistoryEntry fromResultSet(ResultSet rs) throws SQLException {
        return new HistoryManager.HistoryEntry(rs.getString("brand"), rs.getString("version"), rs.getString("origin"), rs.getString("last_login"), rs.getString("first_join"), rs.getString("country"), rs.getBoolean("blocked"), rs.getString("block_reason"));
    }
}

