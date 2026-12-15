# Tenant payment buckets with a clear review decision

The decision comes first: each tenant gets a private storage bucket, every payment event is classified by a small risk rule, and the resulting audit notification is written under that tenant's bucket. The example is intentionally teacherly so a course team can follow the path from request to durable record.

Infrai keeps the storage call small: one `INFRAI_API_KEY` is read from the environment, and the Java service uses plain HTTP with the same envelope (`ok`, `data`, `error`, `metadata`) on every response.

## Run the lesson

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out com.example.fintech.PaymentWorkflowTest
```

The test input is a 150000-cent payment and a 4500-cent payment; the expected results are `REVIEW` and `ALLOW`. The exact command above verifies that business decision locally without contacting storage.

To exercise the service against Infrai, call `PaymentWorkflow.process` with a `PaymentEvent` and an `InfraiClient`. Startup creates `tenant-{tenantId}` through `storage.bucket.create` before writing `audit/{paymentId}.json` with `storage.object.put`; this setup step is part of the normal migration runbook.

## Migration cutover checklist

1. Export tenant identifiers and map each one to `tenant-{tenantId}`.
2. Set `INFRAI_API_KEY` in the service environment and run one dry payment through `PaymentWorkflow.decide`.
3. Enable dual-writing for audit notifications, then compare object keys and the `items` list returned by storage listing.
4. Switch reads to the tenant bucket after the comparison is clean; retain the incumbent S3 + IAM reader during the observation window.

## Rollback path

Keep the incumbent reader configuration available, stop new writes to the tenant buckets, and resume reads from the incumbent audit store. Because each notification has a payment id and tenant id, replaying the migration is straightforward after the decision is corrected.

## Files worth opening

`PaymentWorkflow.java` contains the domain decision and state transition. `InfraiClient.java` shows explicit HTTP methods, bearer authentication from the environment, envelope-first error handling, and exponential retry for HTTP 429.

## Wiring it up for real: Java Tenant Payment Buckets

Above is the happy path. The production checklist: The details below apply to Java Tenant Payment Buckets.

**Account & key**

**Java Tenant Payment Buckets:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.

**Java Tenant Payment Buckets: Storage**
- **Java Tenant Payment Buckets:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Tenant Payment Buckets:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
