package org.jlab.dtm.business.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.EntityManager;
import java.math.BigInteger;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.jlab.dtm.persistence.entity.ApplicationRevisionInfo;
import org.jlab.dtm.persistence.entity.Category;
import org.jlab.dtm.persistence.entity.CategoryMonthlyGoal;
import org.jlab.dtm.persistence.entity.Component;
import org.jlab.dtm.persistence.entity.Event;
import org.jlab.dtm.persistence.entity.EventType;
import org.jlab.dtm.persistence.entity.Incident;
import org.jlab.dtm.persistence.entity.IncidentReview;
import org.jlab.dtm.persistence.entity.MonthlyNote;
import org.jlab.dtm.persistence.entity.Region;
import org.jlab.dtm.persistence.entity.Repair;
import org.jlab.dtm.persistence.entity.SystemEntity;
import org.jlab.dtm.persistence.entity.SystemExpert;
import org.jlab.dtm.persistence.entity.Workgroup;
import org.jlab.dtm.persistence.entity.aud.EventAud;
import org.jlab.dtm.persistence.entity.aud.IncidentAud;
import org.jlab.dtm.persistence.entity.view.EventTimeDown;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Runs SystemFacade's criteria queries through Hibernate against an in-memory H2 database, since
 * Hibernate checks a query's types only when it builds it.
 */
class SystemFacadeTest {

  static SessionFactory sessionFactory;
  static EntityManager em;

  @BeforeAll
  static void createDatabase() {
    Configuration config =
        new Configuration()
            .setProperty(
                "hibernate.connection.url",
                "jdbc:h2:mem:system-facade-test;DB_CLOSE_DELAY=-1;MODE=Oracle")
            .setProperty("hibernate.hbm2ddl.auto", "create-drop")
            .setProperty("hibernate.hbm2ddl.create_namespaces", "true")
            .setProperty("hibernate.integration.envers.enabled", "false")
            .setProperty("jakarta.persistence.validation.mode", "none");
    for (Class<?> entity :
        List.of(
            ApplicationRevisionInfo.class,
            Category.class,
            CategoryMonthlyGoal.class,
            Component.class,
            Event.class,
            EventAud.class,
            EventTimeDown.class,
            EventType.class,
            Incident.class,
            IncidentAud.class,
            IncidentReview.class,
            MonthlyNote.class,
            Region.class,
            Repair.class,
            SystemEntity.class,
            SystemExpert.class,
            Workgroup.class)) {
      config.addAnnotatedClass(entity);
    }
    sessionFactory = config.buildSessionFactory();
    em = sessionFactory.createEntityManager();

    em.getTransaction().begin();
    em.createNativeQuery("insert into DTM_OWNER.REGION (REGION_ID, NAME) values (1, 'Linac')")
        .executeUpdate();
    em.createNativeQuery(
            "insert into DTM_OWNER.SYSTEM (SYSTEM_ID, NAME, SRM_YN, ARCHIVED_YN)"
                + " values (141, 'RF', 'N', 'N'), (142, 'Magnets', 'N', 'N')")
        .executeUpdate();
    em.createNativeQuery(
            "insert into DTM_OWNER.COMPONENT (COMPONENT_ID, NAME, SYSTEM_ID, REGION_ID,"
                + " ARCHIVED_YN) values (2763, '0L03', 141, 1, 'N'),"
                + " (2764, 'MQA0L03', 142, 1, 'N')")
        .executeUpdate();
    em.getTransaction().commit();
  }

  @AfterAll
  static void closeDatabase() {
    if (em != null) {
      em.close();
    }
    if (sessionFactory != null) {
      sessionFactory.close();
    }
  }

  SystemFacade facade() {
    return new SystemFacade() {
      @Override
      protected EntityManager getEntityManager() {
        return em;
      }
    };
  }

  @Test
  void componentFilterFindsTheComponentsSystem() {
    List<SystemEntity> systems =
        facade().findByComponentCategoryAndSystem(BigInteger.valueOf(2763), null, null, null);

    assertEquals(1, systems.size());
    assertEquals(BigInteger.valueOf(141), systems.get(0).getSystemId());
  }

  @Test
  void noFilterFindsAllSystems() {
    List<SystemEntity> systems = facade().findByComponentCategoryAndSystem(null, null, null, null);

    assertEquals(2, systems.size());
  }
}
