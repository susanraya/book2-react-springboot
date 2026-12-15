package app;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.sql.DataSource;
import org.springframework.core.Ordered;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.support.AbstractTestExecutionListener;
import org.springframework.test.context.transaction.TestTransaction;

/**
 * Gives every test that starts Spring the database the app started with. Before the first test, it
 * saves the rows the app's tables hold (rows an {@code ApplicationRunner} saved at startup); after
 * each test, it empties the tables and puts those rows back. The test runs like the real app: no
 * transaction is held open around it, so a lazy load outside a transaction fails in the test as it
 * fails in production. A test marked {@code @Transactional} keeps its own rollback, and a test that
 * starts no Spring is left alone.
 *
 * <p>Registered in {@code src/test/resources/META-INF/spring.factories}.
 */
public class CleanTablesAfterEachTestListener extends AbstractTestExecutionListener {

  private static final Set<String> KEPT =
      Set.of("flyway_schema_history", "databasechangelog", "databasechangeloglock");
  private static final Map<DataSource, Map<String, List<Object[]>>> STARTED_WITH =
      Collections.synchronizedMap(new WeakHashMap<>());

  @Override
  public int getOrder() {
    // After Spring's own transaction listener, so a @Transactional test is seen as one.
    return Ordered.LOWEST_PRECEDENCE - 100;
  }

  @Override
  public void beforeTestMethod(TestContext context) throws SQLException {
    DataSource dataSource = dataSource(context);
    if (dataSource != null && !STARTED_WITH.containsKey(dataSource)) {
      STARTED_WITH.put(dataSource, rows(dataSource));
    }
  }

  @Override
  public void afterTestMethod(TestContext context) throws SQLException {
    DataSource dataSource = dataSource(context);
    if (dataSource == null || TestTransaction.isActive()) {
      return;
    }
    Map<String, List<Object[]>> startedWith = STARTED_WITH.get(dataSource);
    if (startedWith != null) {
      restore(dataSource, startedWith);
    }
  }

  private static DataSource dataSource(TestContext context) {
    if (!context.hasApplicationContext()) {
      return null;
    }
    return context.getApplicationContext().getBeanProvider(DataSource.class).getIfUnique();
  }

  /** Every table's rows, parents before children. */
  private static Map<String, List<Object[]>> rows(DataSource dataSource) throws SQLException {
    Map<String, List<Object[]>> rows = new LinkedHashMap<>();
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement()) {
      for (String table : parentsFirst(connection)) {
        List<Object[]> tableRows = new ArrayList<>();
        try (ResultSet result =
            statement.executeQuery("SELECT * FROM " + quoted(connection, table))) {
          int columns = result.getMetaData().getColumnCount();
          while (result.next()) {
            Object[] row = new Object[columns];
            for (int i = 0; i < columns; i++) {
              row[i] = result.getObject(i + 1);
            }
            tableRows.add(row);
          }
        }
        rows.put(table, tableRows);
      }
    }
    return rows;
  }

  private static void restore(DataSource dataSource, Map<String, List<Object[]>> startedWith)
      throws SQLException {
    try (Connection connection = dataSource.getConnection()) {
      boolean autoCommit = connection.getAutoCommit();
      connection.setAutoCommit(false);
      try (Statement statement = connection.createStatement()) {
        List<String> childrenFirst = new ArrayList<>(parentsFirst(connection));
        Collections.reverse(childrenFirst);
        for (String table : childrenFirst) {
          statement.executeUpdate("DELETE FROM " + quoted(connection, table));
        }
        for (Map.Entry<String, List<Object[]>> table : startedWith.entrySet()) {
          insert(connection, table.getKey(), table.getValue());
        }
        connection.commit();
      } catch (SQLException e) {
        connection.rollback();
        throw e;
      } finally {
        connection.setAutoCommit(autoCommit);
      }
    }
  }

  private static void insert(Connection connection, String table, List<Object[]> rows)
      throws SQLException {
    if (rows.isEmpty()) {
      return;
    }
    List<String> columns = new ArrayList<>();
    try (Statement statement = connection.createStatement();
        ResultSet result =
            statement.executeQuery("SELECT * FROM " + quoted(connection, table) + " WHERE 1 = 0")) {
      ResultSetMetaData meta = result.getMetaData();
      for (int i = 1; i <= meta.getColumnCount(); i++) {
        columns.add(quoted(connection, meta.getColumnName(i)));
      }
    }
    String sql =
        "INSERT INTO "
            + quoted(connection, table)
            + " ("
            + String.join(", ", columns)
            + ") VALUES ("
            + String.join(", ", Collections.nCopies(columns.size(), "?"))
            + ")";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      for (Object[] row : rows) {
        for (int i = 0; i < row.length; i++) {
          insert.setObject(i + 1, row[i]);
        }
        insert.addBatch();
      }
      insert.executeBatch();
    }
  }

  /** A table or column name as the database spells it, quoted so its case is kept. */
  private static String quoted(Connection connection, String name) throws SQLException {
    String quote = connection.getMetaData().getIdentifierQuoteString().trim();
    return quote + name.replace(quote, quote + quote) + quote;
  }

  /** The app's tables in its own schema, a referenced table before the tables that refer to it. */
  private static List<String> parentsFirst(Connection connection) throws SQLException {
    DatabaseMetaData meta = connection.getMetaData();
    String schema = connection.getSchema();
    Map<String, Set<String>> parents = new LinkedHashMap<>();
    try (ResultSet tables = meta.getTables(null, schema, "%", new String[] {"TABLE"})) {
      while (tables.next()) {
        String table = tables.getString("TABLE_NAME");
        if (!KEPT.contains(table.toLowerCase(Locale.ROOT))) {
          parents.put(table, new LinkedHashSet<>());
        }
      }
    }
    for (Map.Entry<String, Set<String>> table : parents.entrySet()) {
      try (ResultSet keys = meta.getImportedKeys(null, schema, table.getKey())) {
        while (keys.next()) {
          String parent = keys.getString("PKTABLE_NAME");
          if (!parent.equals(table.getKey()) && parents.containsKey(parent)) {
            table.getValue().add(parent);
          }
        }
      }
    }
    List<String> ordered = new ArrayList<>();
    Set<String> placed = new LinkedHashSet<>();
    while (ordered.size() < parents.size()) {
      boolean progress = false;
      for (Map.Entry<String, Set<String>> table : parents.entrySet()) {
        if (!placed.contains(table.getKey()) && placed.containsAll(table.getValue())) {
          ordered.add(table.getKey());
          placed.add(table.getKey());
          progress = true;
        }
      }
      if (!progress) {
        // Tables that refer to each other: the rest in any order.
        for (String table : parents.keySet()) {
          if (placed.add(table)) {
            ordered.add(table);
          }
        }
      }
    }
    return ordered;
  }
}
