package eu.dzhw.fdz.metadatamanagement.searchmanagement.documents;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import eu.dzhw.fdz.metadatamanagement.common.domain.I18nString;
import eu.dzhw.fdz.metadatamanagement.common.unittesthelper.util.UnitTestCreateDomainObjectUtils;
import eu.dzhw.fdz.metadatamanagement.datapackagemanagement.domain.DataPackage;
import eu.dzhw.fdz.metadatamanagement.searchmanagement.config.ElasticsearchClientConfiguration;

/**
 * Checks that the search documents and the Elasticsearch mappings agree after approvedUsage of
 * data packages became an {@link I18nString}. A mismatch (e.g. a keyword mapping receiving an
 * object) makes every bulk index request for data packages fail.
 *
 * Runs without Elasticsearch: the document is serialized with the mapper of the Elasticsearch
 * client and compared with the mapping files which are used to create the indices.
 */
public class ApprovedUsageSearchMappingTest {

  private final ObjectMapper elasticsearchMapper = (ObjectMapper) ReflectionTestUtils
      .getField(new ElasticsearchClientConfiguration(), "objectMapper");

  @Test
  public void dataPackageSearchDocumentContainsApprovedUsageAsObject() throws Exception {
    DataPackage dataPackage = UnitTestCreateDomainObjectUtils.buildDataPackage("issue1234");
    dataPackage.setApprovedUsage(new I18nString("Lehre", "Teaching"));

    DataPackageSearchDocument searchDocument = new DataPackageSearchDocument(dataPackage, null,
        null, null, null, null, null, null, null, null, null, null);
    JsonNode json = elasticsearchMapper.valueToTree(searchDocument);

    assertThat(json.path("approvedUsage").isObject(), is(true));
    assertThat(json.path("approvedUsage").path("de").asText(), is("Lehre"));
    assertThat(json.path("approvedUsage").path("en").asText(), is("Teaching"));
  }

  @Test
  public void dataPackageMappingDefinesApprovedUsagePerLanguage() throws Exception {
    JsonNode approvedUsage =
        readMapping("data_packages").path("properties").path("approvedUsage");

    assertThat(approvedUsage.path("type").asText(), is("object"));
    for (String language : new String[] {"de", "en"}) {
      JsonNode field = approvedUsage.path("properties").path(language);
      // the search filter queries "approvedUsage.<language>" with a term query
      assertThat(language, field.path("type").asText(), is("keyword"));
      // full text search
      assertThat(language, field.path("copy_to").asText(), is("all"));
      assertThat(language, field.path("fields").path("ngrams").path("type").asText(),
          is("text"));
    }
  }

  @Test
  public void relatedPublicationMappingCopiesParentStudyOfDataPackagesToAll() throws Exception {
    JsonNode parentStudy = readMapping("related_publications").path("properties")
        .path("dataPackages").path("properties").path("parentStudy");

    for (String language : new String[] {"de", "en"}) {
      JsonNode field = parentStudy.path("properties").path(language);
      assertThat(language, field.path("type").asText(), is("keyword"));
      assertThat(language, field.path("copy_to").asText(), is("all"));
    }
  }

  private JsonNode readMapping(String index) throws IOException {
    try (InputStream inputStream = getClass()
        .getResourceAsStream("/elasticsearch/" + index + "/mapping.json")) {
      return new ObjectMapper().readTree(inputStream);
    }
  }
}
