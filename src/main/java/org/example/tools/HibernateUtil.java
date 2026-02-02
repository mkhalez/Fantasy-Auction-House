package org.example.tools;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class HibernateUtil {
    private static EntityManagerFactory entityManagerFactory;
    private HibernateUtil() {}

    public static void start() {
        entityManagerFactory = createFactory();
    }

    private static EntityManagerFactory createFactory() {
        return Persistence.createEntityManagerFactory("persistence-unit");
    }

    public static EntityManager getEntityManager() {
        return entityManagerFactory.createEntityManager();
    }

    public static void shutdown() {
        entityManagerFactory.close();
    }


}
