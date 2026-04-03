# Bitcoin Address Clustering

Bitcoin transaction graph analysis pipeline for address clustering, entity reconstruction, and user-graph generation.

## Problem
This project reconstructs entity-level structure from raw Bitcoin transaction records. It combines block lookups, transaction dataset generation, joint-control address clustering, and user-graph construction for downstream analysis.

## Approach
- Query historical Bitcoin block data and flatten non-coinbase transactions into input/output records.
- Cluster addresses using the joint-control heuristic: inputs that appear together in the same transaction are assumed to be controlled by the same user.
- Build both `userMap` and `keyMap`, then emit a user-to-user transaction graph.
- Ship a full transaction snapshot and a toy dataset so the clustering stage can be reproduced without live API access.

## Results
- Included full-day snapshot summary from the repository artifacts:
  - Number of inferred users: `61,397`
  - Largest cluster size: `1,737`
- Included datasets:
  - `data/snapshots/transactions_2013-10-25.txt`: full historical transaction snapshot used for clustering.
  - `data/samples/transactions_toy.txt`: compact synthetic transaction sample for quick inspection.
  - `data/snapshots/user_graph_snapshot.txt`: generated user graph from the full snapshot.

## Security Relevance
This repository is the clearest blockchain analytics project in the workspace. It demonstrates address deanonymization heuristics, entity-resolution on financial transaction graphs, and reproducible graph extraction workflows. It is relevant to fraud analysis, crypto compliance tooling, and investigative security engineering.

## How to Run
- Development environment used for local validation:
  - JDK `25.0.1`
  - Source compatibility expectation: Java `8+`
- Compile the Java sources and run the clustering flow against the included full snapshot:

```powershell
powershell -ExecutionPolicy Bypass -File .\run_snapshot_demo.ps1
```

- The script stages `data/snapshots/transactions_2013-10-25.txt` as `transactions.txt`, compiles the code into `bin/`, and runs `runner.ClusterAnalysisReport`.
- Generated outputs will appear in the repository root as `cluster_summary.txt`, `keyMap.txt`, `userMap.txt`, and `userGraph.txt`.
