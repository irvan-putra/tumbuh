#!/usr/bin/env python3
"""Unit tests for tools/coverage_point.py, the appender each gate run writes with.

The module is exercised through its own public surface: the three parsers, the
history file's load/append rules, and main() for each way a run can end. The
history files are written under tmp_path, so nothing here touches the
repository's own coverage-history.json.
"""

import importlib.util
import json
import runpy
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
MODULE = ROOT / "tools" / "coverage_point.py"

_spec = importlib.util.spec_from_file_location("tumbuh_coverage_point", MODULE)
assert _spec is not None and _spec.loader is not None
cpt = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(cpt)


JACOCO = """<?xml version="1.0" encoding="UTF-8"?>
<report name="tumbuh">
  <counter type="INSTRUCTION" missed="1" covered="3"/>
  <counter type="BRANCH" missed="2" covered="2"/>
  <counter type="METHOD" missed="0" covered="4"/>
  <counter type="LINE" missed="1" covered="7"/>
</report>
"""

JACOCO_NO_COUNTERS = """<?xml version="1.0" encoding="UTF-8"?>
<report name="tumbuh">
  <package name="app"/>
</report>
"""

LCOV = """TN:
SF:tools/thing.py
FNF:4
FNH:3
BRF:8
BRH:6
LF:10
LH:9
end_of_record
"""


def test_jacoco_counters_become_percentages_and_counts():
    got = cpt.parse_jacoco(JACOCO)
    assert got["statements"] == 75.0
    assert got["statements_covered"] == 3
    assert got["statements_total"] == 4
    assert got["branches"] == 50.0
    assert got["functions"] == 100.0
    assert got["lines"] == 87.5


def test_a_jacoco_report_without_counters_records_nothing():
    got = cpt.parse_jacoco(JACOCO_NO_COUNTERS)
    assert got == {
        "statements": None,
        "branches": None,
        "functions": None,
        "lines": None,
    }


def test_lcov_reports_lines_branches_and_functions():
    got = cpt.parse_lcov(LCOV)
    assert got["lines"] == 90.0
    assert got["lines_total"] == 10
    assert got["branches"] == 75.0
    assert got["functions"] == 75.0
    # lcov has no statement counter of its own; the line figures stand in.
    assert got["statements"] == 90.0
    assert got["statements_total"] == 10


def test_lcov_without_counters_records_nothing():
    got = cpt.parse_lcov("TN:\nSF:tools/thing.py\nend_of_record\n")
    assert got["lines"] is None
    assert got["branches"] is None
    assert got["functions"] is None


def test_istanbul_total_block_is_read():
    doc = {
        "total": {
            "statements": {"covered": 9, "total": 10},
            "branches": {"covered": 1, "total": 4},
            "functions": {"covered": 2, "total": 2},
            "lines": {"covered": 10, "total": 10},
        }
    }
    got = cpt.parse_istanbul(doc)
    assert got["statements"] == 90.0
    assert got["branches"] == 25.0
    assert got["functions"] == 100.0
    assert got["lines"] == 100.0


def test_istanbul_without_numbers_records_nothing():
    assert cpt.parse_istanbul({})["lines"] is None
    assert (
        cpt.parse_istanbul({"total": {"lines": {"covered": "9", "total": "10"}}})[
            "lines"
        ]
        is None
    )


def test_percentages_are_none_when_there_is_no_total():
    got = cpt._with_percentages({"lines": 0, "lines_total": 0})
    assert got["lines"] is None
    assert "lines_covered" not in got


def test_load_starts_an_empty_history_when_the_file_is_absent(tmp_path):
    got = cpt.load(str(tmp_path / "missing.json"))
    assert got["points"] == []
    assert "started" in got


def test_load_fills_the_keys_an_older_file_may_lack(tmp_path):
    path = tmp_path / "coverage-history.json"
    path.write_text(json.dumps({"points": []}), encoding="utf-8")
    got = cpt.load(str(path))
    assert got["points"] == []
    assert "started" in got


def test_append_adds_a_new_run_and_keeps_the_points_in_time_order():
    doc = {"points": [{"run_id": "2", "run_at": "2026-12-26T02:00:00Z"}]}
    added, why = cpt.append(doc, {"run_id": "1", "run_at": "2026-12-26T01:00:00Z"})
    assert added is True
    assert why == ""
    assert [p["run_id"] for p in doc["points"]] == ["1", "2"]


def test_append_refuses_a_run_that_is_already_recorded():
    doc = {"points": [{"run_id": "1", "run_at": "2026-12-26T01:00:00Z"}]}
    added, why = cpt.append(doc, {"run_id": "1", "run_at": "2026-12-26T02:00:00Z"})
    assert added is False
    assert why == "this run is already recorded"
    assert len(doc["points"]) == 1


def test_append_refuses_a_second_point_with_the_same_measurement():
    first = {
        "run_id": "1",
        "run_at": "2026-12-26T01:00:00Z",
        "commit": "a" * 40,
        "tree": "b" * 40,
        "statements": 100.0,
        "branches": 100.0,
        "functions": 100.0,
        "lines": 100.0,
    }
    doc = {"points": [first]}
    added, why = cpt.append(
        doc, dict(first, run_id="2", run_at="2026-12-26T02:00:00Z")
    )
    assert added is False
    assert why == "this commit, tree and these figures are already recorded"
    assert [p["run_id"] for p in doc["points"]] == ["1"]


def test_append_keeps_a_second_point_that_measured_a_different_tree():
    first = {
        "run_id": "1",
        "run_at": "2026-12-26T01:00:00Z",
        "commit": "a" * 40,
        "tree": "b" * 40,
        "statements": 100.0,
        "branches": 100.0,
        "functions": 100.0,
        "lines": 100.0,
    }
    doc = {"points": [first]}
    added, why = cpt.append(
        doc, dict(first, run_id="2", run_at="2026-12-26T02:00:00Z", tree="c" * 40)
    )
    assert added is True
    assert why == ""
    assert [p["run_id"] for p in doc["points"]] == ["1", "2"]


def test_a_point_carries_the_commit_it_was_given(tmp_path, monkeypatch):
    monkeypatch.setattr(cpt, "head_tree", lambda: None)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(
            [
                "--jacoco",
                str(report),
                "--history",
                str(history),
                "--run-id",
                "6",
                "--commit",
                "d" * 40,
            ]
        )
        == 0
    )
    point = json.loads(history.read_text(encoding="utf-8"))["points"][0]
    assert point["commit"] == "d" * 40
    assert "tree" not in point


def test_head_tree_reads_the_commit_tree(monkeypatch):
    class Done:
        stdout = "0123456789abcdef0123456789abcdef01234567\n"

    monkeypatch.setattr(cpt.subprocess, "run", lambda *a, **k: Done())
    assert cpt.head_tree() == "0123456789abcdef0123456789abcdef01234567"


def test_head_tree_is_none_when_git_cannot_run(monkeypatch):
    def refuse(*a, **k):
        raise OSError("git is not installed")

    monkeypatch.setattr(cpt.subprocess, "run", refuse)
    assert cpt.head_tree() is None


def test_a_point_without_a_commit_or_a_tree_omits_both(tmp_path, monkeypatch):
    monkeypatch.delenv("GITHUB_SHA", raising=False)
    monkeypatch.setattr(cpt, "head_tree", lambda: None)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(["--jacoco", str(report), "--history", str(history), "--run-id", "5"])
        == 0
    )
    point = json.loads(history.read_text(encoding="utf-8"))["points"][0]
    assert "commit" not in point
    assert "tree" not in point


def test_main_records_a_jacoco_point(tmp_path, capsys, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    code = cpt.main(
        ["--jacoco", str(report), "--history", str(history), "--run-id", "77"]
    )

    assert code == 0
    doc = json.loads(history.read_text(encoding="utf-8"))
    assert doc["points"][0]["run_id"] == "77"
    assert doc["points"][0]["lines"] == 87.5
    assert "recorded run 77 (87.5 lines)" in capsys.readouterr().out


def test_main_records_an_lcov_point(tmp_path, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "lcov.info"
    report.write_text(LCOV, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(["--lcov", str(report), "--history", str(history), "--run-id", "5"])
        == 0
    )
    assert json.loads(history.read_text(encoding="utf-8"))["points"][0]["lines"] == 90.0


def test_main_records_an_istanbul_point(tmp_path, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "coverage-summary.json"
    report.write_text(
        json.dumps({"total": {"lines": {"covered": 3, "total": 4}}}), encoding="utf-8"
    )
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(
            ["--istanbul", str(report), "--history", str(history), "--run-id", "6"]
        )
        == 0
    )
    assert json.loads(history.read_text(encoding="utf-8"))["points"][0]["lines"] == 75.0


def test_a_second_run_of_the_same_id_says_already_recorded(
    tmp_path, capsys, monkeypatch
):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"
    args = ["--jacoco", str(report), "--history", str(history), "--run-id", "9"]

    assert cpt.main(args) == 0
    assert cpt.main(args) == 0
    out = capsys.readouterr().out
    assert "nothing to record run 9" in out
    assert "this run is already recorded" in out
    assert len(json.loads(history.read_text(encoding="utf-8"))["points"]) == 1


def test_a_rerun_gets_its_own_id_from_the_attempt(tmp_path, monkeypatch):
    monkeypatch.setenv("GITHUB_RUN_ATTEMPT", "2")
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(["--jacoco", str(report), "--history", str(history), "--run-id", "12"])
        == 0
    )
    assert (
        json.loads(history.read_text(encoding="utf-8"))["points"][0]["run_id"] == "12.2"
    )


def test_the_run_id_can_come_from_the_environment(tmp_path, monkeypatch):
    monkeypatch.setenv("GITHUB_RUN_ID", "88")
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert cpt.main(["--jacoco", str(report), "--history", str(history)]) == 0
    assert (
        json.loads(history.read_text(encoding="utf-8"))["points"][0]["run_id"] == "88"
    )


def test_the_time_can_be_given_rather_than_read_from_the_clock(tmp_path, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"

    assert (
        cpt.main(
            [
                "--jacoco",
                str(report),
                "--history",
                str(history),
                "--run-id",
                "3",
                "--now",
                "2026-12-26T20:00:00Z",
            ]
        )
        == 0
    )
    assert (
        json.loads(history.read_text(encoding="utf-8"))["points"][0]["run_at"]
        == "2026-12-26T20:00:00Z"
    )


def test_no_report_named_is_a_usage_error(tmp_path, capsys):
    code = cpt.main(["--history", str(tmp_path / "h.json")])
    assert code == 2
    assert "name one of --jacoco, --lcov or --istanbul" in capsys.readouterr().err


def test_a_report_with_no_counters_records_nothing(tmp_path, capsys, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO_NO_COUNTERS, encoding="utf-8")

    code = cpt.main(
        [
            "--jacoco",
            str(report),
            "--history",
            str(tmp_path / "h.json"),
            "--run-id",
            "1",
        ]
    )

    assert code == 1
    assert "no counters found" in capsys.readouterr().err


def test_without_a_run_id_nothing_is_recorded(tmp_path, capsys, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ID", raising=False)
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")

    code = cpt.main(["--jacoco", str(report), "--history", str(tmp_path / "h.json")])

    assert code == 2
    assert "no run id" in capsys.readouterr().err


def test_running_the_file_as_a_script_exits_clean(tmp_path, monkeypatch):
    monkeypatch.delenv("GITHUB_RUN_ATTEMPT", raising=False)
    report = tmp_path / "jacoco.xml"
    report.write_text(JACOCO, encoding="utf-8")
    history = tmp_path / "coverage-history.json"
    monkeypatch.setattr(
        sys,
        "argv",
        [
            str(MODULE),
            "--jacoco",
            str(report),
            "--history",
            str(history),
            "--run-id",
            "4",
        ],
    )

    with pytest.raises(SystemExit) as exit_info:
        runpy.run_path(str(MODULE), run_name="__main__")

    assert exit_info.value.code == 0
    assert json.loads(history.read_text(encoding="utf-8"))["points"][0]["run_id"] == "4"


def test_prettier_being_unreachable_keeps_the_plain_form(tmp_path, capsys, monkeypatch):
    """The guard around the formatter: a point in the wrong shape beats no point.

    npx is not on every machine the recorder runs on, and the record step must not
    lose the run because the formatter could not be started.
    """
    history = tmp_path / "coverage-history.json"
    history.write_text('{"points": []}', encoding="utf-8")

    def refuse(*_args, **_kwargs):
        raise OSError("npx not found")

    monkeypatch.setattr(cpt.subprocess, "run", refuse)
    cpt.through_prettier(str(history))

    assert history.read_text(encoding="utf-8") == '{"points": []}'
    err = capsys.readouterr().err
    assert "prettier unavailable" in err
    assert "npx not found" in err
