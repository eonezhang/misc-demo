package cn.tripcrm.cms.server.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 测试专用：把请求头中的隔离上下文绑定到服务端处理请求的线程上，请求结束后清理。 */
public class TestIsolationHeaderFilter extends OncePerRequestFilter {

    public static final String SCHEMA_HEADER = "X-Test-Schema";
    public static final String REDIS_NAMESPACE_HEADER = "X-Test-Redis-Namespace";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String schema = request.getHeader(SCHEMA_HEADER);
        if (schema == null) {
            chain.doFilter(request, response);
            return;
        }
        TestIsolationContext.setSchema(schema);
        TestIsolationContext.setRedisNamespace(request.getHeader(REDIS_NAMESPACE_HEADER));
        try {
            chain.doFilter(request, response);
        } finally {
            TestIsolationContext.clear();
        }
    }
}
