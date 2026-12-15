package com.example.fintech;

import java.util.UUID;

public final class PaymentWorkflow {
  public record PaymentEvent(String tenantId, String paymentId, long amountCents, String currency) {}
  public record Decision(String status, String reason) {}

  public Decision decide(PaymentEvent event) {
    if (event.amountCents() > 100_000) return new Decision("REVIEW", "amount-above-course-policy");
    return new Decision("ALLOW", "within-policy");
  }

  public String process(PaymentEvent event, InfraiClient storage) throws Exception {
    Decision decision = decide(event);
    String bucket = "tenant-" + event.tenantId();
    storage.ensureBucket(bucket);
    String audit = "{\"payment_id\":\"" + event.paymentId() + "\",\"tenant_id\":\"" + event.tenantId()
        + "\",\"status\":\"" + decision.status() + "\",\"reason\":\"" + decision.reason() + "\"}";
    storage.put(bucket, "audit/" + event.paymentId() + ".json", audit, UUID.randomUUID().toString());
    return decision.status();
  }
}
