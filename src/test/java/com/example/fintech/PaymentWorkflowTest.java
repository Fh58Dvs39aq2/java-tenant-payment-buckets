package com.example.fintech;

public final class PaymentWorkflowTest {
  public static void main(String[] args) {
    PaymentWorkflow workflow = new PaymentWorkflow();
    var review = workflow.decide(new PaymentWorkflow.PaymentEvent("school-a", "p-1", 150_000, "USD"));
    var allow = workflow.decide(new PaymentWorkflow.PaymentEvent("school-a", "p-2", 4_500, "USD"));
    if (!"REVIEW".equals(review.status()) || !"ALLOW".equals(allow.status())) throw new AssertionError("risk decision changed");
    System.out.println("PaymentWorkflowTest passed");
  }
}
