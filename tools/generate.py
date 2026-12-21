"""Generate Java types from the structural model."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
model = json.loads((root / "uml/domain.json").read_text(encoding="utf-8"))

for item in model:
    name = item["name"]
    fields = item.get("fields", [])
    parent = item.get("extends")
    prefix = "import java.time.LocalDate;\n\n" if any(t == "LocalDate" for t, _ in fields) else ""
    if item.get("record"):
        params = ", ".join(f"{t} {n}" for t, n in fields)
        source = f"record {name}({params}) {{}}\n"
    else:
        inherited = next((cls["constructor"] for cls in model if cls["name"] == parent), [])
        constructor = item["constructor"]
        params = ", ".join(f"{t} {n}" for t, n in constructor)
        lines = [f'{item.get("modifier", "")}class {name}' + (f" extends {parent}" if parent else "") + " {"]
        lines.extend(f"    final {t} {n};" for t, n in fields)
        lines.append(f"\n    {name}({params}) {{")
        if inherited:
            lines.append("        super(" + ", ".join(n for _, n in inherited) + ");")
        lines.extend(f"        this.{n} = {n};" for _, n in fields)
        lines.extend(["    }", "}", ""])
        source = "\n".join(lines)
    dest = root / "src" / f"{name}.java"
    dest.write_text(prefix + source, encoding="utf-8")
