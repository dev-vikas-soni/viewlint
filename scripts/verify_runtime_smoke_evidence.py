#!/usr/bin/env python3
"""Validate the artifacts produced by the ViewLint emulator release smoke test."""
import hashlib
import json
import pathlib
import struct
import sys
import xml.etree.ElementTree as ET

if len(sys.argv) != 2:
    raise SystemExit("usage: verify_runtime_smoke_evidence.py <runtime-results.json>")

result_path = pathlib.Path(sys.argv[1]).resolve()
if not result_path.is_file():
    raise SystemExit(f"runtime result file is missing: {result_path}")

result = json.loads(result_path.read_text(encoding="utf-8"))
assert result.get("aggregateState") == "PASSED", result.get("aggregateState")
assert result.get("successful") is True, "runtime run did not report successful=true"
counts = result.get("counts") or {}
assert counts.get("PASSED") == 1, f"expected one PASSED scenario, got {counts}"
scenarios = result.get("scenarios") or []
assert len(scenarios) == 1, f"expected one scenario, got {len(scenarios)}"
scenario = scenarios[0]
assert scenario.get("state") == "PASSED", scenario
assert scenario.get("driverId") == "viewlint-emulator-smoke", scenario
assert any(
    observation.get("name") == "smoke-driver-executed"
    for observation in scenario.get("observations", [])
), "smoke driver assertion observation was not recorded"

visual = result.get("visualEvidence") or []
assert len(visual) == 1, f"expected visual evidence for one scenario, got {len(visual)}"
evidence = visual[0]
screenshot = pathlib.Path(evidence["screenshot"])
hierarchy = pathlib.Path(evidence["hierarchy"])
assert screenshot.is_file(), f"screenshot missing: {screenshot}"
assert hierarchy.is_file(), f"UI hierarchy dump missing: {hierarchy}"

png = screenshot.read_bytes()
assert png[:8] == b"\x89PNG\r\n\x1a\n", "screenshot is not a PNG"
assert len(png) >= 24, "PNG screenshot is truncated"
width, height = struct.unpack(">II", png[16:24])
assert width > 0 and height > 0, f"invalid screenshot dimensions: {width}x{height}"
digest = hashlib.sha256(png).hexdigest()
assert digest == evidence.get("screenshotSha256"), "screenshot SHA-256 does not match runtime metadata"

root = ET.parse(hierarchy).getroot()
nodes = root.findall(".//node")
assert nodes, "UIAutomator hierarchy contains no nodes"
visible_text = " ".join(
    " ".join(filter(None, (node.attrib.get("text"), node.attrib.get("content-desc"))))
    for node in nodes
)
assert "ViewLint runtime smoke passed" in visible_text, (
    "expected smoke activity label was not found in the captured UI hierarchy"
)
assert evidence.get("hierarchyNodeCount", 0) > 0, evidence
correlations = evidence.get("sourceCorrelations") or []
assert len(correlations) == 1, f"expected one source/runtime correlation, got {correlations}"
assert correlations[0].get("findingId") == "SMOKE-UI-001", correlations
assert correlations[0].get("confidence") == "HIGH", correlations
assert correlations[0].get("matchedBy") == "resource-id", correlations
assert result.get("cleanupDiagnostics") == [], result.get("cleanupDiagnostics")

print(
    "ViewLint emulator acceptance evidence verified: "
    f"scenario={scenario['id']}, screenshot={width}x{height}, hierarchy_nodes={len(nodes)}, "
    f"sha256={digest}"
)
