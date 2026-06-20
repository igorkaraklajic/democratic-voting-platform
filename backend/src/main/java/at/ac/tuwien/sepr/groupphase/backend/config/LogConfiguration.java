package at.ac.tuwien.sepr.groupphase.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class LogConfiguration {

    private static final Logger log = LoggerFactory.getLogger(LogConfiguration.class);

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> logFilter() {
        log.trace("logFilter()");

        FilterRegistrationBean<OncePerRequestFilter> reg = new FilterRegistrationBean<>(new LogFilter());
        reg.addUrlPatterns("/*");
        reg.setName("logFilter");
        reg.setOrder(Ordered.LOWEST_PRECEDENCE);
        return reg;
    }
}
