package com.company.ecommerce.modules.auditlog.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.company.ecommerce.modules.auditlog.dto.AuditEvent;
import com.company.ecommerce.modules.auditlog.enums.AuditAction;
import com.company.ecommerce.modules.auditlog.enums.AuditModule;
import com.company.ecommerce.modules.auditlog.service.AuditLogService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

@ExtendWith(MockitoExtension.class)
class AuditLogAspectTest {

  @Mock private AuditLogService auditLogService;

  @Test
  void auditableMethod_recordsAuditEventWithEvaluatedEntityId() {
    SampleTarget target = new SampleTarget();
    AspectJProxyFactory factory = new AspectJProxyFactory(target);
    factory.addAspect(new AuditLogAspect(auditLogService));
    SampleTarget proxy = factory.getProxy();

    UUID productId = UUID.randomUUID();
    String result = proxy.updateProduct(productId, Map.of("price", 150, "secretKey", "abc"));

    assertThat(result).isEqualTo("updated");

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditLogService).log(captor.capture());

    AuditEvent event = captor.getValue();
    assertThat(event.getAction()).isEqualTo(AuditAction.UPDATE);
    assertThat(event.getModule()).isEqualTo(AuditModule.PRODUCT);
    assertThat(event.getEntityType()).isEqualTo("PRODUCT");
    assertThat(event.getEntityId()).isEqualTo(productId.toString());
    assertThat(event.getDescription()).isEqualTo("Product updated via AOP");
  }

  static class SampleTarget {
    @Auditable(
        action = AuditAction.UPDATE,
        module = AuditModule.PRODUCT,
        entityType = "PRODUCT",
        entityId = "#id",
        description = "Product updated via AOP")
    public String updateProduct(UUID id, Map<String, Object> payload) {
      return "updated";
    }
  }
}
