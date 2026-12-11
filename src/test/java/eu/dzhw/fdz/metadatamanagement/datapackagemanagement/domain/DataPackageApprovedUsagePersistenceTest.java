package eu.dzhw.fdz.metadatamanagement.datapackagemanagement.domain;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;

import eu.dzhw.fdz.metadatamanagement.AbstractTest;
import eu.dzhw.fdz.metadatamanagement.common.domain.I18nString;
import eu.dzhw.fdz.metadatamanagement.common.service.JaversService;
import eu.dzhw.fdz.metadatamanagement.common.unittesthelper.util.UnitTestCreateDomainObjectUtils;
import eu.dzhw.fdz.metadatamanagement.searchmanagement.repository.ElasticsearchUpdateQueueItemRepository;

/**
 * approvedUsage of data packages changed from String to {@link I18nString}. Existing documents
 * must be converted with scripts/migrate-approved-usage-to-i18n.js.
 */
public class DataPackageApprovedUsagePersistenceTest extends AbstractTest {

  private static final String COLLECTION = "data_packages";

  @Autowired
  private MongoTemplate mongoTemplate;

  @Autowired
  private ElasticsearchUpdateQueueItemRepository elasticsearchUpdateQueueItemRepository;

  @Autowired
  private JaversService javersService;

  @AfterEach
  public void cleanUp() {
    mongoTemplate.getCollection(COLLECTION).deleteMany(new Document());
    elasticsearchUpdateQueueItemRepository.deleteAll();
    javersService.deleteAll();
  }

  @Test
  public void approvedUsageIsStoredAndReadPerLanguage() {
    DataPackage dataPackage = UnitTestCreateDomainObjectUtils.buildDataPackage("issue1234");
    dataPackage.setApprovedUsage(new I18nString("Lehre", "Teaching"));
    mongoTemplate.save(dataPackage);

    Document raw = rawDocument(dataPackage.getId());
    assertThat(raw.get("approvedUsage"), instanceOf(Document.class));
    assertThat(((Document) raw.get("approvedUsage")).getString("de"), is("Lehre"));
    assertThat(((Document) raw.get("approvedUsage")).getString("en"), is("Teaching"));

    DataPackage read = mongoTemplate.findById(dataPackage.getId(), DataPackage.class);
    assertThat(read.getApprovedUsage(), is(new I18nString("Lehre", "Teaching")));
  }

  @Test
  public void migratedDocumentIsReadable() {
    // shape produced by migrate-approved-usage-to-i18n.js
    Document raw = savedRawDocument();
    raw.put("approvedUsage", new Document("de", "Lehre").append("en", ""));
    mongoTemplate.getCollection(COLLECTION).replaceOne(new Document("_id", raw.get("_id")), raw);

    DataPackage read = mongoTemplate.findById(raw.get("_id"), DataPackage.class);
    assertThat(read.getApprovedUsage().getDe(), is("Lehre"));
    assertThat(read.getApprovedUsage().getEn(), is(""));
  }

  @Test
  public void unmigratedStringValueCannotBeRead() {
    // documents in existing databases before running migrate-approved-usage-to-i18n.js
    Document raw = savedRawDocument();
    raw.put("approvedUsage", "Lehre");
    mongoTemplate.getCollection(COLLECTION).replaceOne(new Document("_id", raw.get("_id")), raw);

    assertThrows(RuntimeException.class,
        () -> mongoTemplate.findById(raw.get("_id"), DataPackage.class));
  }

  private Document savedRawDocument() {
    DataPackage dataPackage = UnitTestCreateDomainObjectUtils.buildDataPackage("issue1234");
    mongoTemplate.save(dataPackage);
    return rawDocument(dataPackage.getId());
  }

  private Document rawDocument(String id) {
    return mongoTemplate.getCollection(COLLECTION).find(new Document("_id", id)).first();
  }
}
