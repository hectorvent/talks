# 24 milliseconds: what a local cloud taught me about native Java

Talk outline and live-demo script. Target: Brazilian Java User Group, Quarkus and GraalVM literate. Budget: ~40 min talk + ~5 min Q&A. Spine is a GraalVM native-image case study using Floci as the real-world subject, closing on Testcontainers so the room has something to run that night.

Stats current as of June 2026: Floci AWS at 52 services, 13.6k stars, ~24ms cold start, ~13 MiB idle RAM, ~40 MB native binary, ~90 MB image, 1,968 compatibility tests. LocalStack Community reference points: ~3.3s start, ~143 MiB idle, ~1.0 GB image, auth token required since March 2026.

---

## Arc at a glance

1. Cold open on the number (1 slide, ~2 min)
2. The problem: a local cloud is a dependency you start thousands of times (3 slides, ~4 min)
3. Meet the subject, fast (2 slides, ~2 min)
4. GraalVM native image, the meat (8 slides, ~16 min, includes Demo A)
5. The general lesson (2 slides, ~3 min)
6. The payoff for the room: Testcontainers (4 slides, ~7 min, includes Demo B)
7. Close and Q&A (3 slides, ~3 min)

---

## Section 1: Cold open

**Slide 1, Title**
- "24 milissegundos: o que um cloud local me ensinou sobre Java nativo"
- Your name, handle, "creator and maintainer of Floci". One line: early Quarkus committer. That credential buys you the room's trust on native image.

**Slide 2, The number**
- Full screen: `24 ms`.
- Speaker beat: "That is how long my local AWS takes to be ready to serve requests. Not the JVM warmed up. Ready. Let me show you, then I will tell you how." Trigger Demo A here or tease it for after the problem framing. (See demo script.)

---

## Section 2: The problem

**Slide 3, A local cloud is a dependency, not an app**
- You do not start it once. CI starts it on every pipeline. Every developer starts it on every test run. Multiply by a team, by a year.
- At that frequency, startup time and idle memory are not vanity metrics. They are the product.

**Slide 4, The weight of the incumbent**
- Table, Floci vs LocalStack Community:

  | | Floci (native) | LocalStack Community |
  |---|---|---|
  | Startup | ~24 ms | ~3.3 s |
  | Idle memory | ~13 MiB | ~143 MiB |
  | Image size | ~90 MB | ~1.0 GB |
  | Auth token | None | Required since Mar 2026 |
  | License | MIT | Restricted |

- Speaker beat: a 3 second start is fine once. It is not fine as the first step of 400 test classes.

**Slide 5, The thesis**
- "What if the emulator felt like a native CLI, not a server you wait for?"
- That single requirement is what pushed the whole project onto GraalVM native image. The rest of this talk is what that decision actually cost and bought.

---

## Section 3: Meet the subject, fast

**Slide 6, What Floci is (20 seconds, do not oversell)**
- Free, MIT, local emulator for AWS, Azure, and GCP. Point your existing SDK or CLI at localhost and keep your workflow.
- One container per cloud, one port each. AWS on 4566, Azure on 4577, GCP on 4588.
- Context, not a pitch: 52 AWS services, 13.6k stars. Then move on.

**Slide 7, The stack**
- Java 25, Quarkus, Mandrel and GraalVM native image, Vert.x for HTTP routing and embedded DNS, Netty as the I/O substrate, Maven, single module.
- One sentence that matters: "Everything you are about to hear about native image is from shipping this, not from a benchmark repo."

---

## Section 4: GraalVM native image, the meat

**Slide 8, What native image actually does**
- Ahead-of-time compilation under a closed-world assumption. Every class, method, and reflective access that can run must be known at build time.
- No JIT, no warmup. Much of the initialization happens at build time, so the process is "already warm" when it starts.
- The trade you are signing up for: tiny and instant at runtime, in exchange for declaring all your dynamic behavior up front.

**Slide 9, Show the win before the war stories**
- Table, same binary three ways:

  | | Native | JVM build | LocalStack |
  |---|---|---|---|
  | Startup | ~24 ms | hundreds of ms to seconds | ~3.3 s |
  | Idle RAM | ~13 MiB | typical JVM baseline | ~143 MiB |
  | Artifact | ~40 MB binary, ~90 MB image | needs a JRE | ~1.0 GB image |

- Speaker beat: this is the payoff. Now the honest part, the four places the closed-world assumption fought back.

**Slide 10, Transition**
- "A cloud SDK is one of the most dynamic things you can throw at a static binary. Here is what broke and how it got fixed."

**Slide 11, War story 1: reflection and the SDK contract**
- Cloud SDKs marshal requests and responses through large generated model classes, reflective JSON and XML serialization, and builders.
- Closed-world means every reflective hit has to be reachable and registered, or it fails at runtime, not build time. Missing registration is the classic native-image bug.
- How it is handled: reachability metadata plus Quarkus extensions that register the right classes at build time. Your story here: which service first exposed a missing registration, and how you caught it. (The compat suite of 1,968 tests is your safety net for exactly this.)

**Slide 12, War story 2: build-time vs run-time initialization**
- Quarkus aggressively initializes at build time. That is where most of the 24ms comes from.
- But some things must stay at runtime: anything that reads the environment, opens a socket, or seeds crypto. Initialize those at build time by accident and you bake a value into the binary that should have been read on the user's machine.
- Concrete example to tell: configuration that must reflect the container's actual port and hostname at start, not at build.

**Slide 13, War story 3: dynamic clients inside a static binary**
- Real Docker over mocks means Floci opens a client to the Docker socket to launch Lambda, RDS, Kafka via Redpanda, EKS via k3s, and more. A socket client in a native binary is a runtime-init case, with its own reachability needs.
- Embedded DNS via Vert.x: Floci answers DNS so things like virtual-hosted S3 at localhost.floci.io resolve. DNS in a native image is a known sharp edge.
- TLS at startup: floci-az generates a self-signed cert on boot and caches it. Crypto and certificate generation are exactly the runtime-init, reachability-sensitive paths native image cares about.

**Slide 14, War story 4: resources and the long tail**
- Bundled resources, service loaders, dynamic proxies. The unglamorous 20 percent.
- The honest message: Quarkus absorbs most of this through its extension model, and you only drop down to hand-written native-image config in the corners. That is the real reason a project this dynamic is even feasible as a native binary.

**Slide 15, The cost side, said out loud**
- Native compilation is slow and memory hungry. The dev loop is: develop and test on the JVM, ship native.
- That is why every repo ships both. `floci/floci:latest` is native, `latest-jvm` exists for when you need it. Same for floci-az tags.
- CI implication: you pay the native build once in the pipeline so every consumer pays nothing at startup. That is the whole bet, restated.

---

## Section 5: The general lesson

**Slide 16, Native image is built for processes shaped like this**
- Short-lived, frequently started, dependency-shaped, scale-to-zero.
- CLIs, serverless functions, test infrastructure, sidecars. A local cloud is all four at once, which is why it is almost the ideal native-image workload.

**Slide 17, When not to bother (stay credible)**
- Long-running services with heavy, unpredictable dynamic behavior, where JIT peak throughput matters and a one-time startup cost amortizes to nothing.
- Saying this earns you the rest of the talk. The room has at least one person who has been burned by native image, and you want them nodding, not arguing.

---

## Section 6: The payoff for the room, Testcontainers

**Slide 18, Where 24ms changes your day: tests**
- An emulator you start per test class is only pleasant if it starts instantly. This is the moment the native-image work pays the audience back, not just the maintainer.

**Slide 19, Testcontainers in Java**
- Code slide:

  ```java
  @Testcontainers
  class S3IntegrationTest {

      @Container
      static FlociContainer floci = new FlociContainer();

      @Test
      void createsBucket() {
          S3Client s3 = S3Client.builder()
              .endpointOverride(URI.create(floci.getEndpoint()))
              .region(Region.of(floci.getRegion()))
              .credentialsProvider(StaticCredentialsProvider.create(
                  AwsBasicCredentials.create(floci.getAccessKey(), floci.getSecretKey())))
              .forcePathStyle(true)
              .build();

          s3.createBucket(b -> b.bucket("my-bucket"));
      }
  }
  ```

- Dependency: `io.floci:testcontainers-floci`. Note the TC 2.x and Spring Boot 4.x line uses `2.5.0`.

**Slide 20, Spring Boot, zero config**
- One line: the `spring-boot-testcontainers-floci` module supports `@ServiceConnection`, so Spring wires the endpoint and credentials for you. No manual endpoint override in your test config.
- Mention the other clouds briefly: same pattern reaches Pub/Sub on floci-gcp and Blob, Queue, Table on floci-az.

**Slide 21, Live demo pointer**
- "Let me run it." Trigger Demo B.

---

## Section 7: Close

**Slide 22, Three takeaways**
- Native image turns an emulator from a service you wait for into a tool that is just there.
- The cost is real and it is mostly about declaring dynamic behavior. Quarkus carries most of that weight.
- Match the runtime to the workload. Short-lived and frequently started is where native image wins outright.

**Slide 23, Try it tonight**
- `floci start`, point your SDK at `http://localhost:4566`, run your tests.
- Free, MIT, no account, no token. github.com/floci-io/floci and the Slack community.

**Slide 24, Obrigado**
- Thanks, Q&A, and a contributor invite. Good closing line in PT: "É leve, fofo e sempre gratuito. Contribuições são bem-vindas."

---

## Live-demo script

Two demos. Keep both short. Rehearse both with the network off so a bad conference connection cannot break you.

### Demo A: prove the 24ms and the idle memory (after Slide 2 or Slide 9)

Goal: show "ready" almost instantly and show idle RAM in single-digit to low-double-digit MiB.

Pre-flight:
- Pre-pull the image: `docker pull floci/floci:latest`.
- Have the CLI installed: `floci` on PATH.
- Big terminal font. Clear scrollback.

Steps:
```bash
# 1. Start it and watch the ready line appear almost immediately
floci start

# 2. Confirm the environment is live
floci doctor

# 3. Show idle memory footprint
docker stats --no-stream
```
- Talking point: the startup line lands effectively instantly, and idle memory sits around ~13 MiB. Compare to the LocalStack numbers on the prior slide.
- Optional contrast, only if you have time and a second terminal: start the `latest-jvm` image alongside and let the room feel the difference. Skip under time pressure.

Fallback: a 15 second screen recording of the same sequence, embedded in the slide. If the live run misbehaves, cut to the video without apologizing.

### Demo B: the Testcontainers payoff (after Slide 21)

Goal: a real JUnit test spins up Floci, creates an S3 bucket, passes, and the whole thing feels fast.

Pre-flight:
- A tiny prepared Maven project with `testcontainers-floci`, AWS SDK v2, and the test from Slide 19.
- `floci/floci:latest` already pulled so Testcontainers does not block on a download.
- Run it once before the talk so any first-run cost is gone.

Steps:
```bash
# Run the single integration test and show it pass
mvn -q -Dtest=S3IntegrationTest test
```
- Talking point: container up, bucket created, assertion green. Point at the wall-clock time. This is the 24ms compounding across a real test lifecycle.
- If you want one more beat, open the test and change the bucket name live, rerun, show it is genuinely executing.

Fallback: pre-recorded run of the same command. Also keep a screenshot of the green result as a last resort.

### Demo safety checklist
- Network off during rehearsal and ideally during the talk.
- All images pre-pulled. Docker daemon running. Docker socket accessible (the real-Docker services and Testcontainers both need it).
- Recordings embedded for both demos.
- A printed copy of the two command blocks in case the laptop and projector disagree about fonts.

---

## Notes for tuning

- If you only get 30 minutes, cut Slide 17 and one war story (keep reflection and runtime-init, drop resources or fold it into a sentence), and run only Demo B.
- If this is a keynote slot with 50 minutes, expand Slide 13 into its own mini deep dive with a request trace, and add the GCP single-port HTTP/2 ALPN story as a second architecture beat.
- Keep the floci-az mentions scoped to Storage and Functions, which is what the current README claims and what the compat tests cover. A sharp Java room will check.