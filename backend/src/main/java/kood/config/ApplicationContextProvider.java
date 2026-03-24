package kood.config;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import java.util.Objects;

/**
 * Provides static access to the Spring ApplicationContext.
 * 
 * This is necessary for JPA converters and other classes that are instantiated
 * by frameworks (like Hibernate) outside of Spring's dependency injection
 * container.
 * 
 * Usage:
 * ApplicationContext context =
 * ApplicationContextProvider.getApplicationContext();
 * MyBean bean = context.getBean(MyBean.class);
 */
@Component
public class ApplicationContextProvider implements ApplicationContextAware {
    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(@NonNull ApplicationContext context) {
        ApplicationContextProvider.applicationContext = context;
    }

    /**
     * Returns the Spring ApplicationContext.
     * 
     * @return the ApplicationContext, or null if Spring hasn't initialized yet
     */
    public static ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    /**
     * Get a bean from the ApplicationContext.
     * 
     * @param beanClass The class of the bean to retrieve
     * @param <T>       The type of the bean
     * @return The bean instance, or null if ApplicationContext is not initialized
     */
    public static <T> T getBean(@NonNull Class<T> beanClass) {
        if (applicationContext == null) {
            return null;
        }
        try {
            return applicationContext.getBean(Objects.requireNonNull(beanClass));
        } catch (IllegalStateException e) {
            // ApplicationContext exists but is not yet refreshed/active
            return null;
        }
    }
}
