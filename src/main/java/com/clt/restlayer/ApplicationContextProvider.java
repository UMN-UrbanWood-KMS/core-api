/**
 * Experimental class to provide the Spring Application context such that beans can be
 * referenced from non-Spring classes. This is needed to be able to use the spring methods
 * for storing InformationLink and Error records, such that they are automatically indexed
 * and visible via the Spring interface.
 *
 * This is based the methodology discussed at:
 *      https://stackoverflow.com/questions/34088780/how-to-get-bean-using-application-context-in-spring-boot
 * and
 *    https://stackoverflow.com/questions/51199885/spring-boot-how-to-access-repository-in-java-class-autowired-not-working
 *
 * Ed T. 25-October-18
 */

package com.clt.restlayer;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class ApplicationContextProvider implements ApplicationContextAware {

    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        System.out.println("=============================================================");
        System.out.println("=============================================================");
        System.out.println("=================== SPRING APP CONTEXT SET ==================");
        System.out.println("=============================================================");
        System.out.println("=============================================================");
    }

    public static ApplicationContext getContext() {
        return applicationContext;
    }

}
