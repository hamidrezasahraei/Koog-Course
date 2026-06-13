package com.devhelper.interop

/**
 * Section 7 — where agent-to-agent interop protocols plug in (pointers only, no impl).
 *
 * MCP (this section) connects an agent to TOOL servers. Two sibling protocols connect agents to
 * OTHER AGENTS; Koog exposes them as additional modules you'd wire much like MCP:
 *
 *  • A2A (Agent-to-Agent, by Google) — agents advertise an "agent card" and exchange tasks/
 *    messages over HTTP. In Koog this lives in the `agents-a2a*` modules. You'd expose this
 *    agent as an A2A server, or consume a remote A2A agent as a tool-like capability.
 *      Spec:  https://github.com/google/A2A
 *      Koog:  https://docs.koog.ai  (search "A2A")
 *
 *      // val a2aClient = A2AClient(transport = ...)          // pseudo-code
 *      // val remoteAgentCard = a2aClient.getAgentCard(url)
 *      // val result = a2aClient.sendTask(remoteAgentCard, task)
 *
 *  • ACP (Agent Communication Protocol) — a REST-based standard for agent interoperability.
 *    Plugs in at the same layer: expose Dev Helper as an ACP endpoint, or call other ACP agents.
 *      Spec:  https://agentcommunicationprotocol.dev
 *
 *      // val acpServer = AcpServer { agent = devHelperAgent }  // pseudo-code
 *      // acpServer.start(port = 8080)
 *
 * The teaching point: MCP = tools; A2A/ACP = other agents. Same "merge a capability" mental model.
 */
@Suppress("unused")
private const val INTEROP_NOTES = "See KDoc above for A2A/ACP integration points."
