package io.temporal.spring.boot.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.temporal.client.WorkflowClientOptions;
import io.temporal.spring.boot.TemporalOptionsCustomizer;
import io.temporal.spring.boot.autoconfigure.properties.TemporalProperties;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Tests that {@link AutoConfigurationUtils#chooseTemporalCustomizerBeans(ListableBeanFactory, Map,
 * Class, TemporalProperties)} sorts customizers that declare their order via the {@link Ordered}
 * interface, in addition to {@code @Order} and {@code @Priority} annotations.
 */
class TemporalOptionsCustomizerOrderingTest {

  /**
   * Regression test for a bug where customizers implementing {@link Ordered} without annotations
   * were returned in registration order instead of being sorted by {@link Ordered#getOrder()}.
   */
  @Test
  void sortsCustomizersByOrderedInterfaceValue() {
    TemporalOptionsCustomizer<WorkflowClientOptions.Builder> higherOrder = orderedCustomizer(20);
    TemporalOptionsCustomizer<WorkflowClientOptions.Builder> lowerOrder = orderedCustomizer(10);

    Map<String, TemporalOptionsCustomizer<WorkflowClientOptions.Builder>> customizerMap =
        new LinkedHashMap<>();
    customizerMap.put("higherOrderCustomizer", higherOrder);
    customizerMap.put("lowerOrderCustomizer", lowerOrder);

    ListableBeanFactory beanFactory = mock(ListableBeanFactory.class);
    TemporalProperties properties = mock(TemporalProperties.class);
    when(properties.getNamespaces()).thenReturn(Collections.emptyList());

    List<TemporalOptionsCustomizer<WorkflowClientOptions.Builder>> sorted =
        AutoConfigurationUtils.chooseTemporalCustomizerBeans(
            beanFactory, customizerMap, WorkflowClientOptions.Builder.class, properties);

    assertThat(sorted).containsExactly(lowerOrder, higherOrder);
  }

  /**
   * Verifies that an {@code @Order} annotation on the bean factory method takes precedence over the
   * {@link Ordered} interface on the customizer instance, matching Spring's standard precedence.
   */
  @Test
  void prefersOrderAnnotationOverOrderedInterface() {
    TemporalOptionsCustomizer<WorkflowClientOptions.Builder> annotated = orderedCustomizer(100);
    TemporalOptionsCustomizer<WorkflowClientOptions.Builder> interfaceOnly = orderedCustomizer(50);

    Map<String, TemporalOptionsCustomizer<WorkflowClientOptions.Builder>> customizerMap =
        new LinkedHashMap<>();
    customizerMap.put("annotatedCustomizer", annotated);
    customizerMap.put("interfaceOnlyCustomizer", interfaceOnly);

    ListableBeanFactory beanFactory = mock(ListableBeanFactory.class);
    Order orderAnnotation = mock(Order.class);
    when(orderAnnotation.value()).thenReturn(5);
    when(beanFactory.findAnnotationOnBean("annotatedCustomizer", Order.class))
        .thenReturn(orderAnnotation);

    TemporalProperties properties = mock(TemporalProperties.class);
    when(properties.getNamespaces()).thenReturn(Collections.emptyList());

    List<TemporalOptionsCustomizer<WorkflowClientOptions.Builder>> sorted =
        AutoConfigurationUtils.chooseTemporalCustomizerBeans(
            beanFactory, customizerMap, WorkflowClientOptions.Builder.class, properties);

    assertThat(sorted).containsExactly(annotated, interfaceOnly);
  }

  private static TemporalOptionsCustomizer<WorkflowClientOptions.Builder> orderedCustomizer(
      int order) {
    return new OrderedNoopCustomizer(order);
  }

  private static final class OrderedNoopCustomizer
      implements TemporalOptionsCustomizer<WorkflowClientOptions.Builder>, Ordered {
    private final int order;

    OrderedNoopCustomizer(int order) {
      this.order = order;
    }

    @Override
    public int getOrder() {
      return order;
    }

    @Override
    public WorkflowClientOptions.Builder customize(WorkflowClientOptions.Builder builder) {
      return builder;
    }
  }
}
