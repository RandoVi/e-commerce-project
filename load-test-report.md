# Consolidated Performance Report (20260407_121358)

## Test Scope

- Test 1: platform-critical-load-test.js (platform-critical load test for critical flows)
- Test 2: max-concurrency-breakpoint-test.js (max-concurrency breakpoint test before > 5000ms)
- Test 3: checkout-concurrency-breakpoint-test.js (checkout concurrency breakpoint test before > 5000ms)
- Backend URL: http://localhost:8080

## Fulfillment Summary

| Requirement                                  | Result | Evidence                                                   |
| -------------------------------------------- | ------ | ---------------------------------------------------------- |
| 90% of requests within 2 seconds             | PASS   | p90 latency=19.8511516ms                                   |
| Supports at least 50 concurrent users        | PASS   | checkout safe concurrency reached 199 users before >5000ms |
| Throughput at least 10 TPS during peak       | PASS   | tx throughput=45.98486912084015 tx/s                       |
| Concurrency scenario p95 stays within 3000ms | PASS   | p95 latency=27.6684506ms                                   |
| Checkout latency stays below 5000ms max      | PASS   | max latency=4631.566768ms                                  |

## Transaction Throughput

- Platform-critical test transaction throughput: 45.98486912084015 tx/s
- Platform-critical test HTTP throughput: 175.40303266130542 req/s
- Max-concurrency breakpoint test transaction throughput: 156.43779292320806 tx/s
- Max-concurrency breakpoint test HTTP throughput: 468.21663127904685 req/s
- Checkout concurrency breakpoint test transaction throughput: 98.54331403226271 tx/s
- Checkout concurrency breakpoint test HTTP throughput: 394.17325612905086 req/s

## Expected Throughput Profile

- Normal operating conditions target: 10 tx/s
- Expected peak load target: 20 tx/s
- Observed platform-critical throughput: 45.98486912084015 tx/s

## Latency and Concurrency Breakpoint

- Platform-critical test p90 latency: 19.8511516ms
- Platform-critical test p95 latency: 26.956595099999998ms
- Max-concurrency breakpoint test p95 latency: 152.96937719999997ms
- Max-concurrency breakpoint test p99 latency: 2867.748098159994ms
- Max-concurrency breakpoint test max latency: 5613.677634ms
- Checkout concurrency breakpoint test p95 latency: 578.0940651499982ms
- Checkout concurrency breakpoint test p99 latency: 2273.55572488ms
- Checkout concurrency breakpoint test max latency: 4631.566768ms
- Maximum checkout concurrent users before response times exceed 5000ms: 200
- Maximum observed checkout concurrent users: 200

## Resource Pressure (CPU / Memory)

- Docker CPU readings are percentages of allocated cores, so values above 100% are possible on multi-core containers.

- Platform-critical test peak CPU: 777.88%
- Platform-critical test peak memory: 7.04%
- Max-concurrency breakpoint test peak CPU: 422.61%
- Max-concurrency breakpoint test peak memory: 7.02%
- Checkout concurrency breakpoint test peak CPU: 344.17%
- Checkout concurrency breakpoint test peak memory: 7.28%
- First sample where CPU or memory exceeded 90% (platform-critical test): 2026-04-07T09:13:59Z,271.86,6.87
- First sample where CPU or memory exceeded 90% (max-concurrency breakpoint test): 2026-04-07T09:20:31Z,111.47,6.95
- First sample where CPU or memory exceeded 90% (checkout concurrency breakpoint test): 2026-04-07T09:23:12Z,114.67,4.73

## Performance Bottlenecks

- Backend processing pressure indicator (platform-critical test p95): 26.956595099999998ms
- Backend processing pressure indicator (max-concurrency breakpoint test p95): 152.96937719999997ms
- Backend processing pressure indicator (checkout concurrency breakpoint test p95): 578.0940651499982ms
- Failure pressure indicator (platform-critical test error rate): 20.60%
- Failure pressure indicator (max-concurrency breakpoint test error rate): 0.00%
- Failure pressure indicator (checkout concurrency breakpoint test error rate): 25.00%
