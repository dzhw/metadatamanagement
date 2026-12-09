package eu.dzhw.fdz.metadatamanagement.ordermanagement.domain;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tests the (de)serialization of the approved usage of an ordered data package which is sent by
 * the shopping cart either as plain string (legacy) or as German/English object.
 */
public class OrderedDataPackageTest {

  private final JsonMapper mapper = JsonMapper.builder().build();

  private OrderedDataPackage read(String approvedUsageJson) {
    return mapper.readValue("{\"id\":\"stu-gra2005$\",\"approvedUsage\":" + approvedUsageJson + "}",
        OrderedDataPackage.class);
  }

  @Test
  public void plainStringIsKeptAndNotChangedByLocalization() {
    OrderedDataPackage dataPackage = read("\"  wissenschaftliche Nutzung  \"");

    assertThat(dataPackage.getApprovedUsage(), is("wissenschaftliche Nutzung"));
    assertThat(dataPackage.getApprovedUsageTranslations(), is(nullValue()));

    dataPackage.localizeApprovedUsage("en");

    assertThat(dataPackage.getApprovedUsage(), is("wissenschaftliche Nutzung"));
  }

  @Test
  public void objectIsLocalizedToGerman() {
    OrderedDataPackage dataPackage = read("{\"de\":\" Lehre \",\"en\":\" Teaching \"}");

    assertThat(dataPackage.getApprovedUsage(), is(nullValue()));

    dataPackage.localizeApprovedUsage("de");

    assertThat(dataPackage.getApprovedUsage(), is("Lehre"));
    assertThat(dataPackage.getApprovedUsageTranslations(), is(nullValue()));
  }

  @Test
  public void objectIsLocalizedToEnglish() {
    OrderedDataPackage dataPackage = read("{\"de\":\"Lehre\",\"en\":\"Teaching\"}");

    dataPackage.localizeApprovedUsage("en");

    assertThat(dataPackage.getApprovedUsage(), is("Teaching"));
  }

  @Test
  public void unknownOrMissingLanguageFallsBackToGerman() {
    OrderedDataPackage unknown = read("{\"de\":\"Lehre\",\"en\":\"Teaching\"}");
    unknown.localizeApprovedUsage("fr");
    assertThat(unknown.getApprovedUsage(), is("Lehre"));

    OrderedDataPackage missing = read("{\"de\":\"Lehre\",\"en\":\"Teaching\"}");
    missing.localizeApprovedUsage(null);
    assertThat(missing.getApprovedUsage(), is("Lehre"));
  }

  @Test
  public void emptyEnglishFallsBackToGerman() {
    // this is the state of all data packages after migrate-approved-usage-to-i18n.js
    OrderedDataPackage dataPackage = read("{\"de\":\"Lehre\",\"en\":\"\"}");

    dataPackage.localizeApprovedUsage("en");

    assertThat(dataPackage.getApprovedUsage(), is("Lehre"));
  }

  @Test
  public void missingGermanFallsBackToEnglish() {
    OrderedDataPackage dataPackage = read("{\"en\":\"Teaching\"}");

    dataPackage.localizeApprovedUsage("de");

    assertThat(dataPackage.getApprovedUsage(), is("Teaching"));
  }

  @Test
  public void nullStaysNull() {
    OrderedDataPackage explicitNull = read("null");
    explicitNull.localizeApprovedUsage("de");
    assertThat(explicitNull.getApprovedUsage(), is(nullValue()));

    OrderedDataPackage missing =
        mapper.readValue("{\"id\":\"stu-gra2005$\"}", OrderedDataPackage.class);
    missing.localizeApprovedUsage("de");
    assertThat(missing.getApprovedUsage(), is(nullValue()));
  }

  @Test
  public void nestedStructuresAreRejected() {
    assertThrows(JacksonException.class, () -> read("{\"de\":{\"x\":\"y\"},\"en\":\"Teaching\"}"));
    assertThrows(JacksonException.class, () -> read("{\"de\":[\"Lehre\"]}"));
    assertThrows(JacksonException.class, () -> read("[\"Lehre\"]"));
  }

  @Test
  public void translationsAreNeverSerialized() {
    OrderedDataPackage dataPackage = read("{\"de\":\"Lehre\",\"en\":\"Teaching\"}");

    String json = mapper.writeValueAsString(dataPackage);
    assertThat(json, not(containsString("approvedUsageTranslations")));

    dataPackage.localizeApprovedUsage("en");

    json = mapper.writeValueAsString(dataPackage);
    assertThat(json, containsString("\"approvedUsage\":\"Teaching\""));
    assertThat(json, not(containsString("approvedUsageTranslations")));
  }
}
