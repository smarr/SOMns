"use strict";

import { expect } from "chai";
import { X_OK } from "constants";
import * as fs from "fs";
import { createLineBreakpointData, createSectionBreakpointData, SourceMessage } from "../src/messages";
import { BreakpointType as BT, SteppingType as ST } from "./somns-support";
import { ControllerWithInitialBreakpoints, expectSourceCoordinate, expectStack, HandleStoppedAndGetStackTrace, PING_PONG_URI, SOM, TestConnection, getCmd } from "./test-setup";



let connectionPossible = false;
function onlyWithConnection(fn) {
  return function() {
    if (connectionPossible) {
      return fn();
    } else {
      this.skip();
    }
  };
}

describe("Basic Project Setup", () => {
  describe("SOMns is testable", () => {
    it("SOMns executable should be in SOM_BASEPATH", (done) => {
      fs.access(SOM, X_OK, (err) => {
        expect(err).to.be.null;
        done();
      });
    });

    it("should be possible to connect", done => {
      const conn = new TestConnection();
      conn.fullyConnected.then(_ => {
        conn.close(done);
        connectionPossible = true;
      });
      conn.fullyConnected.catch(reason => {
        done(reason);
      });
    });
  });
});

describe("Basic Protocol", function() {
  let conn: TestConnection;

  const closeConnectionAfterSuite = (done) => {
    conn.fullyConnected.then(_ => { conn.close(done); });
    conn.fullyConnected.catch(reason => done(reason));
  };

  describe("source message", () => {
    let sourceP: Promise<SourceMessage>;

    before("Start SOMns and Connect", () => {
      conn = new TestConnection();
      const ctrl = new ControllerWithInitialBreakpoints([], conn);
      let firstSourceCaptured = false;
      sourceP = new Promise<SourceMessage>((resolve, reject) => {
        conn.fullyConnected.catch(reject);
        ctrl.onReceivedSource = (msg: SourceMessage) => {
          if (firstSourceCaptured) { return; };
          firstSourceCaptured = true;
          resolve(msg);
        };
      });
    });

    after(closeConnectionAfterSuite);

    it("should have sources", onlyWithConnection(() => {
      return sourceP.then(sourceMsg => {
        const source = sourceMsg.source;
        expect(source.mimeType).to.equal("application/x-newspeak-som-ns");
        expect(source.name).to.equal("Platform.ns");
        expect(source).to.have.property("sourceText");
        expect(source).to.have.property("uri");
      });
    }));

    it("should have source sections", onlyWithConnection(() => {
      return sourceP.then(sourceMsg => {
        const s = sourceMsg.source;
        for (let ss of s.sections) {
          expectSourceCoordinate(ss);
          return;
        }
      });
    }));

    it("should have methods", onlyWithConnection(() => {
      return sourceP.then(sourceMsg => {
        const s = sourceMsg.source;
        for (let method of s.methods) {
          expect(method).to.have.property("name");
          expect(method).to.have.property("definition");

          const def = method.definition[0];
          expectSourceCoordinate(def);
          expectSourceCoordinate(method.sourceSection);
          return;
        }
      });
    }));
  });

  const breakpointTests = {
    "setting a line breakpoint":
      [{
        test: "accept line breakpoint, and halt on expected line",
        breakpoint: createLineBreakpointData(PING_PONG_URI, 92, true),
        stackLength: 6,
        topMethod: "PingPong>>#benchmark",
        line: 92
      }],

    "setting a source section sender breakpoint":
      [{
        test: "accept send breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 23, 14, 3, BT.MSG_SENDER, true),
        stackLength: 2,
        topMethod: "Ping>>#ping",
        line: 23
      }],

    "setting a source section asynchronous method before execution breakpoint":
      [{
        test: "accept async method before execution breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 22, 9, 203, BT.ASYNC_MSG_BEFORE_EXEC, true),
        stackLength: 1,
        topMethod: "Ping>>#ping",
        line: 22
      }],

    "setting a source section asynchronous message after execution breakpoint":
      [{
        test: "accept async message after execution breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 69, 9, 87, BT.ASYNC_MSG_AFTER_EXEC, true),
        stackLength: 1,
        topMethod: "Pong>>#ping:",
        line: 69
      }],

    "setting a source section receiver breakpoint":
      [{
        test: "accept send breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 23, 14, 3, BT.MSG_RECEIVER, true),
        stackLength: 1,
        topMethod: "Pong>>#ping:",
        line: 69
      }],

    "setting a source section promise resolver breakpoint":
      [{
        test: "for normal resolution, accept promise resolver breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 95, 16, 3, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Ping>>#start",
        line: 16
      },
      {
        test: "for null resolution, accept promise resolver breakpoint for null resolution, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 23, 14, 3, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Pong>>#ping:",
        line: 69
      },
      {
        test: "for chained resolution, accept promise resolver breakpoint for chained resolution, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 26, 19, 3, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Ping>>#validate:",
        line: 33
      },
      {
        test: "on unresolved explicit promise, accept promise resolver breakpoint on unresolved explicit promise, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 92, 29, 17, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Pong>>#stop",
        line: 80
      },
      {
        test: "on resolved explicit promise, accept promise resolution breakpoint on resolved explicit promise, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 41, 21, 17, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Thing>>#println",
        line: 76
      },
      {
        test: "on resolved explicit promise, accept promise resolver breakpoint on resolved explicit promise, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 41, 21, 17, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Ping>>#validNumber:",
        line: 49
      },
      {
        test: "on whenResolved, accept promise resolver breakpoint on whenResolved, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 27, 17, 32, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Ping>>#λping@27@31:",
        line: 27
      },
      {
        test: "onError, accept promise resolver breakpoint onError, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 78, 18, 50, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Pong>>#λstop@78@27:",
        line: 78
      },
      {
        test: "whenResolvedOnError, accept promise resolver breakpoint whenResolvedOnError, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 34, 17, 91, BT.PROMISE_RESOLVER, true),
        stackLength: 1,
        topMethod: "Ping>>#λvalidate@34@77:",
        line: 34
      }],

    "setting a source section promise resolution breakpoint":
      [{
        test: "for normal resolution, accept promise resolution breakpoint, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 95, 16, 3, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Thing>>#println",
        line: 76
      },
      {
        test: "for chained resolution, accept promise resolution breakpoint for chained resolution, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 26, 19, 3, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Ping>>#λping@27@31:",
        line: 27
      },
      {
        test: "on unresolved explicit promise, accept promise resolution breakpoint on unresolved explicit promise, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 92, 29, 17, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "PingPong>>#λbenchmark@97@44:",
        line: 98
      },
      {
        test: "on whenResolved, accept promise resolution breakpoint on whenResolved, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 27, 17, 32, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Thing>>#println",
        line: 76
      },
      {
        test: "onError, accept promise resolution breakpoint onError, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 78, 18, 50, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Thing>>#println",
        line: 76
      },
      {
        test: "whenResolvedOnError, accept promise resolution breakpoint on whenResolvedOnError, and halt on expected source section",
        breakpoint: createSectionBreakpointData(PING_PONG_URI, 34, 17, 91, BT.PROMISE_RESOLUTION, true),
        stackLength: 1,
        topMethod: "Thing>>#println",
        line: 76
      }]
  };

  for (const suiteName in breakpointTests) {
    const suite = breakpointTests[suiteName];

    describe(suiteName, () => {
      suite.forEach(testDesc => {
        describe("should", () => {
          let ctrl: HandleStoppedAndGetStackTrace;

          before("Start SOMns and Connect", () => {
            conn = new TestConnection();
            ctrl = new HandleStoppedAndGetStackTrace([testDesc.breakpoint], conn, conn.fullyConnected);
          });

          after(closeConnectionAfterSuite);

          afterEach(function() {
            if (this.currentTest.state === "failed") {
              console.log("Failed test: " + suiteName);
              console.log("To reproduce the issue:");
              console.log("\tcmd: " + getCmd());
              console.log("\tbp: " + JSON.stringify(testDesc.breakpoint));
            }
          });

          it(testDesc.test, onlyWithConnection(() => {
            return ctrl.stackPs[0].then(msg => {
              expectStack(msg.stackFrames, testDesc.stackLength, testDesc.topMethod, testDesc.line);
            });
          }));
        });
      });
    });
  }

  describe("overlapping actor breakpoints", () => {
    let ctrl: HandleStoppedAndGetStackTrace;

    before("Start SOMns and Connect", () => {
      conn = new TestConnection();
      const beforeExecution = createSectionBreakpointData(PING_PONG_URI, 69, 9, 87,
        BT.ASYNC_MSG_BEFORE_EXEC, true);
      const beforeResolution = createSectionBreakpointData(PING_PONG_URI, 23, 14, 3,
        BT.PROMISE_RESOLVER, true);
      ctrl = new HandleStoppedAndGetStackTrace([beforeExecution, beforeResolution],
        conn, conn.fullyConnected, 2);
    });

    after(closeConnectionAfterSuite);

    it("should hit the entry breakpoint before stepping to the resolver", onlyWithConnection(async () => {
      const entry = await ctrl.stackPs[0];
      expectStack(entry.stackFrames, 1, "Pong>>#ping:", 69);
      expect(ctrl.stopReasons[0]).to.equal("breakpoint");
      conn.sendDebuggerAction(ST.RESUME, ctrl.stoppedActivities[0]);

      const exit = await ctrl.stackPs[1];
      expectStack(exit.stackFrames, 1, "Pong>>#ping:", 69);
      expect(exit.activityId).to.equal(entry.activityId);
      expect(ctrl.stopReasons[1]).to.equal("step");
    }));
  });

  describe("single stepping", () => {
    // Capture suspended events
    let ctrl: HandleStoppedAndGetStackTrace;

    before("Start SOMns and Connect", () => {
      const breakpoint = createSectionBreakpointData(PING_PONG_URI, 23, 14, 3,
        BT.MSG_SENDER, true);
      conn = new TestConnection();
      const wrongLength = createSectionBreakpointData(PING_PONG_URI, 95, 16, 4,
        BT.MSG_SENDER, true);
      ctrl = new HandleStoppedAndGetStackTrace([wrongLength, breakpoint],
        conn, conn.fullyConnected, 4);
    });

    after(closeConnectionAfterSuite);

    it("should stop initially at breakpoint", onlyWithConnection(() => {
      return ctrl.stackPs[0].then(msg => {
        expectStack(msg.stackFrames, 2, "Ping>>#ping", 23);
      });
    }));

    it("should single stepping", onlyWithConnection(() => {
      return new Promise((resolve, _reject) => {
        ctrl.stackPs[0].then(_ => {
          conn.fullyConnected.then(_ => {
            conn.sendDebuggerAction(ST.STEP_INTO, ctrl.stoppedActivities[0]);
          });

          const p = ctrl.stackPs[1].then(msgAfterStep => {
            expectStack(msgAfterStep.stackFrames, 2, "Ping>>#ping", 24);
          });
          resolve(p);
        });
      });
    }));

    it("should be possible to dynamically activate line breakpoints",
      onlyWithConnection(() => {
        return Promise.all([
          ctrl.stackPs[1].then(_ => {
            conn.fullyConnected.then(_ => {
              // set another breakpoint, after stepping, and with connection
              const lbp = createLineBreakpointData(PING_PONG_URI, 22, true);
              conn.updateBreakpoint(lbp);
              conn.sendDebuggerAction(ST.RESUME, ctrl.stoppedActivities[1]);
            });
          }),
          ctrl.stackPs[2].then(msgLineBP => {
            expectStack(msgLineBP.stackFrames, 1, "Ping>>#ping", 22);
          })]);
      }));

    it("should be possible to disable a line breakpoint",
      onlyWithConnection(() => {
        return new Promise((resolve, _reject) => {
          ctrl.stackPs[2].then(_ => {
            conn.fullyConnected.then(_ => {
              const lbp23 = createLineBreakpointData(PING_PONG_URI, 23, true);
              conn.updateBreakpoint(lbp23);

              const lbp22 = createLineBreakpointData(PING_PONG_URI, 22, false);
              conn.updateBreakpoint(lbp22);
              conn.sendDebuggerAction(ST.RESUME, ctrl.stoppedActivities[2]);

              const p = ctrl.stackPs[3].then(msgLineBP => {
                expectStack(msgLineBP.stackFrames, 1, "Ping>>#ping", 23);
              });
              resolve(p);
            });
          });
        });
      }));
  });
});
