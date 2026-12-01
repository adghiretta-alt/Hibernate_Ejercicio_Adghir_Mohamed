package com.project;

import org.hibernate.Hibernate;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;

import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.Set;

public class Manager {

    private static SessionFactory factory;

    public static void createSessionFactory() {
        try {
            Configuration configuration = new Configuration();

            // Carreguem hibernate.properties des de src/main/resources
            Properties properties = new Properties();
            try (InputStream input = Manager.class.getClassLoader().getResourceAsStream("hibernate.properties")) {
                if (input != null) {
                    properties.load(input);
                    configuration.setProperties(properties);
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }

            // Registrem les classes anotades amb JPA
            configuration.addAnnotatedClass(Ciutat.class);
            configuration.addAnnotatedClass(Ciutada.class);

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties())
                    .build();

            factory = configuration.buildSessionFactory(serviceRegistry);
        } catch (Throwable ex) {
            System.err.println("Failed to create sessionFactory object." + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static void close() {
        if (factory != null) {
            factory.close();
        }
    }

    public static Ciutat addCiutat(String nom, String pais, int poblacio) {
        Session session = factory.openSession();
        Transaction tx = null;
        Ciutat result = null;
        try {
            tx = session.beginTransaction();
            result = new Ciutat(nom, pais, poblacio);
            session.persist(result);
            tx.commit();
        } catch (Exception e) {
            if (tx != null)
                tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
        return result;
    }

    public static Ciutada addCiutada(String nom, String cognom, int edat) {
        Session session = factory.openSession();
        Transaction tx = null;
        Ciutada result = null;
        try {
            tx = session.beginTransaction();
            result = new Ciutada(nom, cognom, edat);
            session.persist(result);
            tx.commit();
        } catch (Exception e) {
            if (tx != null)
                tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
        return result;
    }

    public static void updateCiutat(long ciutatId, String nom, String pais, int poblacio, Set<Ciutada> ciutadans) {
        Session session = factory.openSession();
        Transaction tx = null;
        try {
            tx = session.beginTransaction();
            Ciutat ciutat = session.get(Ciutat.class, ciutatId);
            if (ciutat != null) {
                ciutat.setNom(nom);
                ciutat.setPais(pais);
                ciutat.setPoblacio(poblacio);

                // Desvinculem els ciutadans anteriors que ja no estiguin al nou Set
                if (ciutat.getCiutadans() != null) {
                    for (Ciutada oldC : ciutat.getCiutadans()) {
                        if (ciutadans == null || !ciutadans.contains(oldC)) {
                            oldC.setCiutat(null);
                            session.merge(oldC);
                        }
                    }
                }

                // Vinculem els nous ciutadans a aquesta ciutat
                ciutat.getCiutadans().clear();
                if (ciutadans != null) {
                    for (Ciutada c : ciutadans) {
                        Ciutada managedC = session.get(Ciutada.class, c.getCiutadaId());
                        if (managedC != null) {
                            managedC.setCiutat(ciutat);
                            ciutat.getCiutadans().add(managedC);
                            session.merge(managedC);
                        }
                    }
                }
                session.merge(ciutat);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null)
                tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

    public static void updateCiutada(long ciutadaId, String nom, String cognom, int edat) {
        Session session = factory.openSession();
        Transaction tx = null;
        try {
            tx = session.beginTransaction();
            Ciutada ciutada = session.get(Ciutada.class, ciutadaId);
            if (ciutada != null) {
                ciutada.setNom(nom);
                ciutada.setCognom(cognom);
                ciutada.setEdat(edat);
                session.merge(ciutada);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null)
                tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

    public static <T> void delete(Class<? extends T> clazz, Serializable id) {
        Session session = factory.openSession();
        Transaction tx = null;
        try {
            tx = session.beginTransaction();
            T obj = session.get(clazz, id);
            if (obj != null) {
                // Si esborrem una ciutat, desassignem els seus ciutadans perquè no quedin
                // referències trencades
                if (obj instanceof Ciutat) {
                    Ciutat c = (Ciutat) obj;
                    for (Ciutada ciutada : c.getCiutadans()) {
                        ciutada.setCiutat(null);
                        session.merge(ciutada);
                    }
                }
                session.remove(obj);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null)
                tx.rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

    public static Ciutat getCiutatWithCiutadans(long ciutatId) {
        Session session = factory.openSession();
        Ciutat ciutat = null;
        try {
            ciutat = session.get(Ciutat.class, ciutatId);
            if (ciutat != null) {
                Hibernate.initialize(ciutat.getCiutadans());
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            session.close();
        }
        return ciutat;
    }

    public static <T> List<T> listCollection(Class<T> clazz, String where) {
        Session session = factory.openSession();
        List<T> result = null;
        try {
            String hql = "FROM " + clazz.getSimpleName();
            if (where != null && !where.trim().isEmpty()) {
                hql += " WHERE " + where;
            }
            result = session.createQuery(hql, clazz).getResultList();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            session.close();
        }
        return result;
    }

    public static <T> String collectionToString(Class<? extends T> clazz, Collection<?> collection) {
        StringBuilder txt = new StringBuilder();
        if (collection != null) {
            for (Object obj : collection) {
                txt.append(obj.toString()).append("\n");
            }
        }
        return txt.toString();
    }
}