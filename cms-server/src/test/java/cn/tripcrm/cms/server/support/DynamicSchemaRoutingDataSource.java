package cn.tripcrm.cms.server.support;


import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

public class DynamicSchemaRoutingDataSource extends DelegatingDataSource {

    public DynamicSchemaRoutingDataSource(DataSource targetDataSource) {
        super(targetDataSource);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return wrapConnection(super.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return wrapConnection(super.getConnection(username, password));
    }

    private Connection wrapConnection(Connection target) {
        String activeSchema = TestIsolationContext.getSchema();
        if (activeSchema != null) {
            try {
                // 每次从池中获取连接时，切换至当前测试上下文的 schema
                target.setSchema(activeSchema);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to switch PostgreSQL schema to " + activeSchema, e);
            }
        }

        // 代理 connection.close()，归还连接前重置回 public schema
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                new ConnectionCloseHandler(target)
        );
    }

    private record ConnectionCloseHandler(Connection target) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("close".equals(method.getName())) {
                try {
                    if (!target.isClosed()) {
                        target.setSchema("public");
                    }
                } catch (Exception ignored) {
                }
            }
            return method.invoke(target, args);
        }
    }
}