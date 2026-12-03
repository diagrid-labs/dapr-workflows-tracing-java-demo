package io.diagrid.workflows;

import io.dapr.springboot.DaprAutoConfiguration;
import io.dapr.workflows.client.DaprWorkflowClient;
import io.dapr.workflows.client.WorkflowRuntimeStatus;
import io.dapr.workflows.client.WorkflowState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Characterization tests: pin the HTTP response of /start and the output of SimpleWorkflow.
 */
@SpringBootTest(classes = {TestWorkflowsApplication.class, DaprTestContainersConfig.class,
    DaprAutoConfiguration.class},
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class WorkflowOutputTests {

  @LocalServerPort
  private int port;

  @Autowired
  private DaprWorkflowClient workflowClient;

  RestTestClient client;

  @BeforeEach
  void setUp() {
    client = RestTestClient.bindToServer()
        .baseUrl("http://localhost:" + port)
        .build();
    org.testcontainers.Testcontainers.exposeHostPorts(8080);
  }

  private WorkflowPayload runWorkflow(WorkflowPayload input) throws TimeoutException {
    EntityExchangeResult<String> result = client.post()
        .uri("/start")
        .contentType(MediaType.APPLICATION_JSON)
        .body(input)
        .exchange()
        .expectStatus().isOk()
        .returnResult(String.class);

    String instanceId = result.getResponseBody();
    assertNotNull(instanceId);
    assertTrue(!instanceId.isBlank());

    WorkflowState state = workflowClient.waitForWorkflowCompletion(instanceId, Duration.ofSeconds(60), true);
    assertEquals(WorkflowRuntimeStatus.COMPLETED, state.getRuntimeStatus());
    WorkflowPayload output = state.readOutputAs(WorkflowPayload.class);
    assertEquals(instanceId, output.getWorkflowId());
    assertEquals("SimpleWorkflow", output.getWorkflowName());
    return output;
  }

  @Test
  void workflowWithContentRunsAllActivitiesInOrder() throws Exception {
    WorkflowPayload output = runWorkflow(new WorkflowPayload(null, null, "test content"));

    assertEquals("test content", output.getContent());
    assertEquals(List.of("FirstActivity", "SecondActivity", "ThirdActivity",
        "SequentialActivity", "ConditionalActivity"), output.getExecutedActivities());
  }

  @Test
  void workflowWithoutContentSkipsConditionalActivity() throws Exception {
    WorkflowPayload output = runWorkflow(new WorkflowPayload(null, null, null));

    assertEquals(List.of("FirstActivity", "SecondActivity", "ThirdActivity",
        "SequentialActivity"), output.getExecutedActivities());
  }

  @Test
  void startWithoutBodyUsesEmptyPayload() throws Exception {
    EntityExchangeResult<String> result = client.post()
        .uri("/start")
        .exchange()
        .expectStatus().isOk()
        .returnResult(String.class);
    assertNotNull(result.getResponseBody());
    WorkflowState state = workflowClient.waitForWorkflowCompletion(result.getResponseBody(),
        Duration.ofSeconds(60), true);
    assertEquals(WorkflowRuntimeStatus.COMPLETED, state.getRuntimeStatus());
    assertEquals(List.of("FirstActivity", "SecondActivity", "ThirdActivity", "SequentialActivity"),
        state.readOutputAs(WorkflowPayload.class).getExecutedActivities());
  }
}
