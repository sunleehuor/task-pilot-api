package com.company.taskpilot.common.annotations.temporary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.company.taskpilot.common.exceptions.GlobalExceptionHandler;
import com.company.taskpilot.common.exceptions.TemporaryClosedException;
import com.company.taskpilot.common.libs.MessageService;
import com.company.taskpilot.common.logging.SensitiveDataMasker;
import com.company.taskpilot.common.responses.ApiErrorResponse;
import com.company.taskpilot.modules.auditlog.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class TemporaryAspectTest {

  @Test
  void temporaryAnnotatedMethod_throwsTemporaryClosedExceptionWithDefaultMessageKey() {
    AspectJProxyFactory factory = new AspectJProxyFactory(new MethodTemporaryTarget());
    factory.addAspect(new TemporaryAspect());
    MethodTemporaryTarget proxy = factory.getProxy();

    assertThatThrownBy(proxy::closedEndpoint)
        .isInstanceOf(TemporaryClosedException.class)
        .hasMessage("error.temporaryClosed");

    assertThat(proxy.openEndpoint()).isEqualTo("ok");
  }

  @Test
  void temporaryAnnotatedClass_throwsTemporaryClosedExceptionWithCustomMessage() {
    AspectJProxyFactory factory = new AspectJProxyFactory(new ClassTemporaryTarget());
    factory.addAspect(new TemporaryAspect());
    ClassTemporaryTarget proxy = factory.getProxy();

    assertThatThrownBy(proxy::anyEndpoint)
        .isInstanceOf(TemporaryClosedException.class)
        .hasMessage("custom.closed");
  }

  @Test
  void globalExceptionHandler_handlesTemporaryClosedExceptionWith500() {
    MessageService messageService = mock(MessageService.class);
    when(messageService.get("error.temporaryClosed")).thenReturn("Temporarily closed");
    @SuppressWarnings("unchecked")
    ObjectProvider<SensitiveDataMasker> maskerProvider = mock(ObjectProvider.class);
    @SuppressWarnings("unchecked")
    ObjectProvider<AuditLogService> auditProvider = mock(ObjectProvider.class);

    GlobalExceptionHandler handler =
        new GlobalExceptionHandler(messageService, maskerProvider, auditProvider);
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI("/api/v1/auth/login");

    ResponseEntity<ApiErrorResponse> response =
        handler.handleTemporaryClosed(
            new TemporaryClosedException("error.temporaryClosed"), request);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().status()).isEqualTo(500);
    assertThat(response.getBody().message()).isEqualTo("Temporarily closed");
    assertThat(response.getBody().path()).isEqualTo("/api/v1/auth/login");
  }

  static class MethodTemporaryTarget {
    @Temporary
    public String closedEndpoint() {
      return "should-not-run";
    }

    public String openEndpoint() {
      return "ok";
    }
  }

  @Temporary(message = "custom.closed")
  static class ClassTemporaryTarget {
    public String anyEndpoint() {
      return "should-not-run";
    }
  }
}
