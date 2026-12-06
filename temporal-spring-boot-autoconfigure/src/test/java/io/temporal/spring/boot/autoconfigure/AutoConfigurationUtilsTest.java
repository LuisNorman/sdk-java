package io.temporal.spring.boot.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.temporal.common.converter.DataConverter;
import io.temporal.spring.boot.autoconfigure.properties.NonRootNamespaceProperties;
import io.temporal.spring.boot.autoconfigure.properties.TemporalProperties;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests that {@link AutoConfigurationUtils#chooseDataConverter(Map, DataConverter,
 * TemporalProperties)} selects the correct {@link DataConverter} for the root client when non-root
 * namespaces are configured.
 */
class AutoConfigurationUtilsTest {

  /**
   * Regression test for a bug where configuring a non-root namespace with its own aliased {@code
   * DataConverter} caused the root client to silently fall back to {@code GlobalDataConverter}
   * because every candidate was filtered out of the selection list.
   */
  @Test
  void fallsBackToMainWhenNamespaceFiltersAllCandidates() {
    DataConverter mainDataConverter = mock(DataConverter.class);
    DataConverter assignDataConverter = mock(DataConverter.class);
    Map<String, DataConverter> dataConverters = new LinkedHashMap<>();
    dataConverters.put("mainDataConverter", mainDataConverter);
    dataConverters.put("assignDataConverter", assignDataConverter);

    TemporalProperties properties = propertiesWithNamespaces(namespace("partner", "assign"));

    DataConverter chosen =
        AutoConfigurationUtils.chooseDataConverter(dataConverters, mainDataConverter, properties);

    assertThat(chosen).isSameAs(mainDataConverter);
  }

  /**
   * Verifies the existing fallback-to-null behavior is preserved when every candidate is filtered
   * out and no {@code mainDataConverter} is provided.
   */
  @Test
  void returnsNullWhenAllCandidatesFilteredWithoutMain() {
    DataConverter assignDataConverter = mock(DataConverter.class);
    Map<String, DataConverter> dataConverters = new LinkedHashMap<>();
    dataConverters.put("assignDataConverter", assignDataConverter);

    TemporalProperties properties = propertiesWithNamespaces(namespace("partner", "assign"));

    DataConverter chosen =
        AutoConfigurationUtils.chooseDataConverter(dataConverters, null, properties);

    assertThat(chosen).isNull();
  }

  /** Verifies the single-candidate branch returns that candidate unchanged. */
  @Test
  void returnsSingleCandidateWhenOnlyOnePresent() {
    DataConverter onlyConverter = mock(DataConverter.class);
    Map<String, DataConverter> dataConverters = new LinkedHashMap<>();
    dataConverters.put("customDataConverter", onlyConverter);

    TemporalProperties properties = propertiesWithNamespaces();

    DataConverter chosen =
        AutoConfigurationUtils.chooseDataConverter(dataConverters, null, properties);

    assertThat(chosen).isSameAs(onlyConverter);
  }

  /**
   * Verifies the existing selection logic that prefers {@code mainDataConverter} when multiple
   * non-namespace-aliased candidates remain after filtering.
   */
  @Test
  void prefersMainWhenCandidatesRemainAfterFilter() {
    DataConverter mainDataConverter = mock(DataConverter.class);
    DataConverter assignDataConverter = mock(DataConverter.class);
    DataConverter otherDataConverter = mock(DataConverter.class);
    DataConverter anotherDataConverter = mock(DataConverter.class);
    Map<String, DataConverter> dataConverters = new LinkedHashMap<>();
    dataConverters.put("mainDataConverter", mainDataConverter);
    dataConverters.put("assignDataConverter", assignDataConverter);
    dataConverters.put("otherDataConverter", otherDataConverter);
    dataConverters.put("anotherDataConverter", anotherDataConverter);

    TemporalProperties properties = propertiesWithNamespaces(namespace("partner", "assign"));

    DataConverter chosen =
        AutoConfigurationUtils.chooseDataConverter(dataConverters, mainDataConverter, properties);

    assertThat(chosen).isSameAs(mainDataConverter);
  }

  private static TemporalProperties propertiesWithNamespaces(
      NonRootNamespaceProperties... namespaces) {
    TemporalProperties properties = mock(TemporalProperties.class);
    when(properties.getNamespaces()).thenReturn(Arrays.asList(namespaces));
    return properties;
  }

  private static NonRootNamespaceProperties namespace(String namespace, String alias) {
    NonRootNamespaceProperties ns = mock(NonRootNamespaceProperties.class);
    when(ns.getNamespace()).thenReturn(namespace);
    when(ns.getAlias()).thenReturn(alias);
    return ns;
  }
}
