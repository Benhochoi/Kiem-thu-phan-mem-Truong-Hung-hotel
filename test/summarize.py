"""
Tính lại độc lập toàn bộ chỉ số hiệu năng (Min, Avg, P95, Max, Throughput, Error Rate)
từ nhật ký mẫu đo thô raw_samples_log.csv, phase_runs.csv và case_runs.csv.
Xuất đồng thời:
  1. ket_qua_hieu_nang_recomputed.csv (mở trực tiếp bằng Excel)
  2. phase_summary.csv (thống kê chi tiết từng bậc tải / pha)
  3. ket_qua_hieu_nang_recomputed.md (bảng Markdown chuẩn Mục 3.2.5 để dán vào báo cáo Word)
"""
import csv
import math
import statistics
import sys
from collections import defaultdict
from datetime import datetime
from pathlib import Path


def read_csv(p: Path):
    with p.open(encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


def parse_utc(s: str) -> datetime:
    return datetime.fromisoformat(s.replace("Z", "+00:00"))


def p95_nearest_rank(xs):
    s = sorted(xs)
    return s[math.ceil(0.95 * len(s)) - 1]


def compute_stats(rows, secs: float):
    x = [float(r["elapsed_ms"]) for r in rows]
    fail = sum(r["success"].lower() != "true" for r in rows)
    tp = (len(x) / secs) if secs > 0 else 0.0
    err = (100.0 * fail / len(x)) if x else 0.0
    return len(x), min(x), statistics.mean(x), p95_nearest_rank(x), max(x), tp, err


def measured_seconds(rows, ps):
    # JDBC: cửa sổ tải theo kế hoạch + thời gian drain yêu cầu bắt đầu trong cửa sổ
    if ps:
        a = min(parse_utc(p["start_utc"]) for p in ps)
        b = max([parse_utc(p["end_utc"]) for p in ps] + [parse_utc(r["end_utc"]) for r in rows])
        return max(0.001, (b - a).total_seconds())
    # GUI: tổng thời lượng các thao tác đo (không cộng thời gian setup, tạo phòng, kiểm tra DB ngoài đồng hồ)
    return max(0.001, sum(float(r["elapsed_ms"]) for r in rows) / 1000.0)


def main():
    root = Path(sys.argv[1])
    raw = read_csv(root / "raw_samples_log.csv")
    cases = {r["test_id"]: r for r in read_csv(root / "case_runs.csv")}
    phases = read_csv(root / "phase_runs.csv")

    groups = defaultdict(list)
    for r in raw:
        groups[r["test_id"]].append(r)

    expected = {
        **{f"PERF-{i:02d}": 30 for i in range(1, 8)},
        "PERF-17": 100,
        "PERF-18": 100,
        "PERF-20": 100,
    }
    threshold = {
        "PERF-01": 2000.0,
        "PERF-02": 2000.0,
        **{f"PERF-{i:02d}": 3000.0 for i in range(3, 8)},
    }

    fields = [
        "test_id", "layer", "samples", "min_ms", "avg_ms", "p95_ms", "max_ms",
        "throughput_req_s", "error_rate_pct", "case_status", "notes"
    ]

    summary = []
    for i in range(1, 21):
        tc = f"PERF-{i:02d}"
        rows = groups[tc]
        c = cases.get(tc)
        ps = [p for p in phases if p["test_id"] == tc]
        layer = "GUI" if i in (1, 2, 3, 4, 5, 6, 7, 17, 18, 20) else "JDBC"

        if not rows:
            summary.append({
                "test_id": tc,
                "layer": layer,
                "samples": 0,
                "min_ms": "",
                "avg_ms": "",
                "p95_ms": "",
                "max_ms": "",
                "throughput_req_s": "",
                "error_rate_pct": "",
                "case_status": "INCOMPLETE" if c else "NOT RUN",
                "notes": c["detail"] if (c and c.get("detail")) else "Chưa thực thi trong phiên này",
            })
            continue

        n, mi, av, p, ma, tp, err = compute_stats(rows, measured_seconds(rows, ps))
        notes = []
        status = "PASS"

        if not c or c["execution_status"] != "COMPLETED" or (tc in expected and n != expected[tc]) or (layer == "JDBC" and not ps):
            status = "INCOMPLETE"
            notes.append("Thiếu mẫu đo hoặc ca chưa hoàn tất (kiểm tra case_runs.csv)")

        if tc == "PERF-18" and (sum(r["phase"] == "login" for r in rows) != 50 or sum(r["phase"] == "logout" for r in rows) != 50):
            status = "INCOMPLETE"
            notes.append("Cần đủ 50 lần đăng nhập + 50 lần đăng xuất")

        if tc == "PERF-20" and (sum(r["phase"] == "rent" for r in rows) != 50 or sum(r["phase"] == "checkout_no_goods" for r in rows) != 50):
            status = "INCOMPLETE"
            notes.append("Cần đủ 50 giao dịch thuê + 50 giao dịch trả/thanh toán")

        if tc in threshold and ma > threshold[tc]:
            notes.append(f"Max ({ma:.2f} ms) vượt ngưỡng NFR ({threshold[tc]:.0f} ms)")
            if status == "PASS":
                status = "FAIL"

        if i in (8, 9, 14, 16) and (err > 0 or p > (2000.0 if i == 8 else 3000.0)):
            notes.append("Không đạt ngưỡng P95 hoặc tỷ lệ lỗi 0%")
            if status == "PASS":
                status = "FAIL"

        if i == 10 and (err >= 1.0 or p > 3000.0):
            notes.append("Không đạt ngưỡng P95 <= 3000 ms hoặc Error Rate < 1%")
            if status == "PASS":
                status = "FAIL"

        if i == 11 and err >= 1.0:
            notes.append("Tỷ lệ lỗi >= 1%")
            if status == "PASS":
                status = "FAIL"

        if layer == "GUI" and err > 0:
            notes.append("Có mẫu giao diện/xác minh CSDL thất bại")
            if status == "PASS":
                status = "FAIL"

        if i in (12, 13, 15, 19) and err > 0:
            notes.append("Có lỗi truy vấn ở pha chịu tải cao; cần đối chiếu khả năng phục hồi")
            if status == "PASS":
                status = "REVIEW"

        if i in (12, 13, 15, 19) and status == "PASS":
            status = "REVIEW"
            notes.append("Đối chiếu điểm suy giảm/ổn định & phục hồi ở PERF-14/16 trước khi chốt PASS trong báo cáo")

        if layer == "GUI":
            notes.append("Đo GUI Swing E2E trên EDT; Throughput = số mẫu / tổng thời gian thao tác đo")
        else:
            notes.append("Đo tầng CSDL bằng Java Multi-threaded JDBC Harness (không phải JMeter)")

        if c and c.get("detail"):
            notes.append(c["detail"])

        summary.append(dict(zip(fields, [
            tc, layer, n,
            f"{mi:.2f}", f"{av:.2f}", f"{p:.2f}", f"{ma:.2f}",
            f"{tp:.2f}", f"{err:.2f}", status, "; ".join(notes)
        ])))

    # 1. Xuất CSV tổng hợp
    with (root / "ket_qua_hieu_nang_recomputed.csv").open("w", encoding="utf-8-sig", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(summary)

    # 2. Xuất CSV chi tiết từng pha / bậc tải
    phase_rows_out = []
    with (root / "phase_summary.csv").open("w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(["test_id", "phase", "target_threads", "samples", "min_ms", "avg_ms", "p95_ms", "max_ms", "throughput_req_s", "error_rate_pct"])
        for ph in phases:
            rows = [r for r in groups[ph["test_id"]] if r["phase"] == ph["phase"]]
            if rows:
                n, *values = compute_stats(rows, measured_seconds(rows, [ph]))
                prow = [ph["test_id"], ph["phase"], ph["target_threads"], n, *[f"{v:.2f}" for v in values]]
                w.writerow(prow)
                phase_rows_out.append(prow)

    # 3. Xuất Markdown chuẩn Mục 3.2.5 để dán trực tiếp vào Word
    fixture_info = (root / "fixture.txt").read_text(encoding="utf-8") if (root / "fixture.txt").exists() else ""
    md = [
        "# KẾT QUẢ KIỂM THỬ HIỆU NĂNG TÍNH LẠI TỪ LOG THÔ (`raw_samples_log.csv`)",
        "",
        f"- **Tổng số mẫu đo thô đã ghi nhận:** `{len(raw)}` mẫu",
        f"- **Thư mục bằng chứng:** `{root}`",
        "- **Phân tách tầng đo:**",
        "  - `GUI` (`PERF-01..07`, `PERF-17`, `PERF-18`, `PERF-20`): Đo **Giao diện Java Swing thật trên EDT** (từ lúc kích hoạt sự kiện người dùng đến khi cửa sổ/bảng phản hồi, đóng hộp thoại, hoàn tất vẽ Swing và kiểm chứng CSDL).",
        "  - `JDBC` (`PERF-08..16`, `PERF-19`): Đo **Tầng truy cập CSDL SQL Server** bằng **Java Multi-threaded JDBC Harness** (mỗi luồng giữ kết nối mở sẵn trước cửa sổ tải; **không sử dụng Apache JMeter**).",
        "",
        "## 1. Bảng tổng hợp kết quả Mục 3.2.5",
        "",
        "| Mã TC | Tầng đo | Số mẫu | Min (ms) | Avg (ms) | P95 (ms) | Max (ms) | Throughput | Error Rate | Kết quả |",
        "| :--- | :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | :---: |",
    ]
    for r in summary:
        if r["samples"] == 0:
            md.append(f"| {r['test_id']} | {r['layer']} | — | — | — | — | — | — | — | {r['case_status']} |")
        else:
            md.append(
                f"| {r['test_id']} | {r['layer']} | {r['samples']} | {r['min_ms']} | {r['avg_ms']} | "
                f"{r['p95_ms']} | {r['max_ms']} | {r['throughput_req_s']} req/s | {r['error_rate_pct']}% | {r['case_status']} |"
            )

    if phase_rows_out:
        md.extend([
            "",
            "## 2. Thống kê chi tiết theo từng pha / bậc tải JDBC (`phase_summary.csv`)",
            "",
            "| Mã TC | Pha tải | Số luồng | Số mẫu | Min (ms) | Avg (ms) | P95 (ms) | Max (ms) | Throughput | Error Rate |",
            "| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |",
        ])
        for pr in phase_rows_out:
            md.append(f"| {pr[0]} | {pr[1]} | {pr[2]} | {pr[3]} | {pr[4]} | {pr[5]} | {pr[6]} | {pr[7]} | {pr[8]} req/s | {pr[9]}% |")

    md.extend([
        "",
        "## 3. Ghi chú đánh giá từng ca",
        "",
    ])
    for r in summary:
        if r["samples"] != 0 or r["case_status"] != "NOT RUN":
            md.append(f"- **{r['test_id']} ({r['case_status']}):** {r['notes']}")

    if fixture_info:
        md.extend([
            "",
            "## 4. Thông tin dữ liệu chuẩn bị (`fixture.txt`)",
            "",
            "```text",
            fixture_info.strip(),
            "```",
            "",
        ])

    (root / "ket_qua_hieu_nang_recomputed.md").write_text("\n".join(md), encoding="utf-8")
    print(f" -> Đã tổng hợp độc lập từ {len(raw)} mẫu đo thô: {root / 'ket_qua_hieu_nang_recomputed.md'}")


if __name__ == "__main__":
    main()
