package com.example.app.workbench;

import co.vimagox.abanico.test.AbanicoChecks;
import co.vimagox.abanico.test.AbanicoRunner;
import org.junit.runner.RunWith;

/** Every variant of every component: it builds and lays out, and breaks no accessibility rule. No pictures. */
@RunWith(AbanicoRunner.class)
@AbanicoChecks(pictures = false)
public class WorkbenchChecksTest {
}
