# AI Agents
An agent is essentially a loop around an LLM: the model decides whether to answer or call a
tool, tools run and return results, and the loop continues until the model produces a final
answer. Koog models this loop explicitly with graph strategies (nodes and edges).
