package com.practice.ebaf.db;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nạp file .sql tách ngoài Java, kiểm tra quy tắc DB2 (WITH UR, cấm NULLIF(':PARAM','')),
 * xử lý block điều kiện động và bind tham số :PARAM sang JDBC PreparedStatement (?).
 */
public final class SqlLoader {

    private static final Pattern DYNAMIC_IF_PATTERN = Pattern.compile(
            "/\\*#IF\\s+([A-Za-z0-9_]+)\\s*\\*/(.*?)/\\*#ENDIF\\*/",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private static final Pattern NULLIF_EMPTY_PATTERN = Pattern.compile(
            "NULLIF\\s*\\(\\s*':[^']*'\\s*,\\s*''\\s*\\)",
            Pattern.CASE_INSENSITIVE);

    private SqlLoader() {
    }

    public static PreparedSql prepare(String sqlKey, Map<String, Object> params) {
        String rawSql = loadRawSql(sqlKey);
        return prepareFromRaw(sqlKey, rawSql, params);
    }

    public static PreparedSql prepareFromRaw(String sqlKey, String rawSql, Map<String, Object> params) {
        Map<String, Object> safeParams = params == null
                ? Collections.<String, Object>emptyMap()
                : params;

        String cleaned = stripLineComments(rawSql).trim();
        String expanded = applyDynamicBlocks(cleaned, safeParams).trim();
        if (expanded.endsWith(";")) {
            expanded = expanded.substring(0, expanded.length() - 1).trim();
        }

        validateDb2Rules(sqlKey, expanded);
        return bindNamedParameters(expanded, safeParams);
    }

    public static String loadRawSql(String sqlKey) {
        if (sqlKey == null || sqlKey.trim().isEmpty()) {
            throw new SqlValidationException("SQL key must not be empty");
        }
        List<String> candidates = buildResourceCandidates(sqlKey.trim());
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = SqlLoader.class.getClassLoader();
        }
        for (String path : candidates) {
            InputStream is = cl.getResourceAsStream(path);
            if (is != null) {
                try {
                    return readUtf8(is);
                } catch (IOException e) {
                    throw new DataAccessException("Failed to read SQL resource: " + path, e);
                } finally {
                    try {
                        is.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        throw new DataAccessException("SQL resource not found for key '" + sqlKey + "'. Tried: " + candidates);
    }

    static List<String> buildResourceCandidates(String sqlKey) {
        List<String> list = new ArrayList<String>();
        String normalized = sqlKey.startsWith("/") ? sqlKey.substring(1) : sqlKey;
        if (normalized.endsWith(".sql")) {
            list.add(normalized);
            if (!normalized.startsWith("sql/")) {
                list.add("sql/" + normalized);
            }
            return list;
        }

        int lastDot = normalized.lastIndexOf('.');
        if (lastDot < 0) {
            list.add(normalized + ".sql");
            list.add("sql/" + normalized + ".sql");
            return list;
        }

        String sqlName = normalized.substring(lastDot + 1);
        String moduleOrPkg = normalized.substring(0, lastDot);
        int prevDot = moduleOrPkg.lastIndexOf('.');
        if (prevDot > 0) {
            String pkg = moduleOrPkg.substring(0, prevDot);
            String modName = moduleOrPkg.substring(prevDot + 1);
            String pkgPath = pkg.replace('.', '/');
            int lastPkgDot = pkg.lastIndexOf('.');
            String shortFolder = lastPkgDot >= 0 ? pkg.substring(lastPkgDot + 1) : pkg;

            list.add("sql/" + shortFolder + "/" + sqlName + ".sql");
            list.add("sql/" + shortFolder + "/" + modName + "." + sqlName + ".sql");
            list.add(pkgPath + "/" + sqlName + ".sql");
            list.add(pkgPath + "/" + modName + "." + sqlName + ".sql");
        } else {
            String prefixGuess = extractPrefixFolder(moduleOrPkg);
            if (prefixGuess != null) {
                list.add("sql/" + prefixGuess + "/" + sqlName + ".sql");
            }
            list.add("sql/" + moduleOrPkg + "/" + sqlName + ".sql");
            list.add("sql/" + moduleOrPkg + "." + sqlName + ".sql");
        }
        return list;
    }

    private static String extractPrefixFolder(String moduleName) {
        int underscore = moduleName.indexOf('_');
        if (underscore > 0) {
            return moduleName.substring(0, underscore).toLowerCase();
        }
        return null;
    }

    static String stripLineComments(String sql) {
        StringBuilder out = new StringBuilder();
        String[] lines = sql.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) {
                continue;
            }
            out.append(line).append('\n');
        }
        return out.toString();
    }

    static String applyDynamicBlocks(String sql, Map<String, Object> params) {
        Matcher matcher = DYNAMIC_IF_PATTERN.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String paramName = matcher.group(1);
            String body = matcher.group(2);
            Object value = params.get(paramName);
            boolean present = isParamPresent(value);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(present ? body : ""));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static boolean isParamPresent(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof String) {
            return !((String) value).trim().isEmpty();
        }
        if (value instanceof Collection<?>) {
            return !((Collection<?>) value).isEmpty();
        }
        return true;
    }

    static void validateDb2Rules(String sqlKey, String sql) {
        if (sql.isEmpty()) {
            throw new SqlValidationException("SQL is empty for key: " + sqlKey);
        }
        String upper = sql.toUpperCase().replaceAll("\\s+", " ").trim();
        if (upper.startsWith("SELECT ") || upper.startsWith("WITH ")) {
            if (!upper.endsWith(" WITH UR")) {
                throw new SqlValidationException(
                        "DB2 hard rule violation: SELECT query must end with 'WITH UR' (key=" + sqlKey + ")");
            }
        }
        if ((upper.startsWith("INSERT ") || upper.startsWith("UPDATE "))
                && NULLIF_EMPTY_PATTERN.matcher(sql).find()) {
            throw new SqlValidationException(
                    "DB2 hard rule violation: NULLIF(':PARAM','') is forbidden in INSERT/UPDATE (key=" + sqlKey + ")");
        }
    }

    static PreparedSql bindNamedParameters(String sql, Map<String, Object> params) {
        StringBuilder jdbcSql = new StringBuilder();
        List<Object> values = new ArrayList<Object>();

        boolean inSingleQuote = false;
        int len = sql.length();
        for (int i = 0; i < len; i++) {
            char ch = sql.charAt(i);
            if (ch == '\'') {
                jdbcSql.append(ch);
                if (inSingleQuote && i + 1 < len && sql.charAt(i + 1) == '\'') {
                    jdbcSql.append('\'');
                    i++;
                } else {
                    inSingleQuote = !inSingleQuote;
                }
                continue;
            }
            if (!inSingleQuote && ch == ':' && i + 1 < len && isParamStart(sql.charAt(i + 1))) {
                int end = i + 1;
                while (end < len && isParamPart(sql.charAt(end))) {
                    end++;
                }
                String name = sql.substring(i + 1, end);
                if (!params.containsKey(name)) {
                    throw new SqlValidationException("Missing SQL parameter :" + name);
                }
                Object val = params.get(name);
                if (val instanceof Collection<?>) {
                    Collection<?> col = (Collection<?>) val;
                    if (col.isEmpty()) {
                        throw new SqlValidationException("Collection SQL parameter :" + name + " must not be empty");
                    }
                    int idx = 0;
                    for (Object item : col) {
                        if (idx > 0) {
                            jdbcSql.append(", ");
                        }
                        jdbcSql.append('?');
                        values.add(item);
                        idx++;
                    }
                } else {
                    jdbcSql.append('?');
                    values.add(val);
                }
                i = end - 1;
            } else {
                jdbcSql.append(ch);
            }
        }
        return new PreparedSql(jdbcSql.toString(), values);
    }

    private static boolean isParamStart(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private static boolean isParamPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static String readUtf8(InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return new String(baos.toByteArray(), StandardCharsets.UTF_8);
    }

    public static final class PreparedSql {
        private final String jdbcSql;
        private final List<Object> parameters;

        public PreparedSql(String jdbcSql, List<Object> parameters) {
            this.jdbcSql = jdbcSql;
            this.parameters = Collections.unmodifiableList(new ArrayList<Object>(parameters));
        }

        public String getJdbcSql() {
            return jdbcSql;
        }

        public List<Object> getParameters() {
            return parameters;
        }
    }
}
