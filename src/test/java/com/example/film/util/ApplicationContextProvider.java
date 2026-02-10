package com.example.film.util;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * A Spring {@link ApplicationContextAware} component that stores the
 * {@link ApplicationContext} in a static field, allowing test code to fetch
 * beans from anywhere (e.g. static helper methods).
 *
 * <p>Because it is annotated with {@code @Component} and lives under the
 * base package {@code com.example.film}, it is automatically discovered
 * during component‑scan.</p>
 */
@Component
public class ApplicationContextProvider implements ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        context = applicationContext;
    }

    /**
     * Retrieve a bean from the Spring context.
     *
     * @param beanClass the class of the bean you need
     * @param <T>       bean type
     * @return the bean instance
     */
    public static <T> T getBean(Class<T> beanClass) {
        if (context == null) {
            throw new IllegalStateException(
                "Spring ApplicationContext has not been injected yet. " +
                "Make sure the test is run with @SpringBootTest (or similar).");
        }
        return context.getBean(beanClass);
    }
}