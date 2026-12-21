"""Rebuild the PlantUML class diagram from compiled Java classes."""
import argparse
import re
import subprocess
from pathlib import Path

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--javap", default="javap")
args = parser.parse_args()
names = sorted(file.stem for file in (root / "out").glob("*.class"))
if not names:
    parser.error("Compile src/*.java into out first")
result = subprocess.run(
    [args.javap, "-private", "-classpath", str(root / "out"), *names],
    check=True, capture_output=True, text=True,
)
lines = [
    "@startuml", "title Университетская информационная система — классы Java",
    "skinparam classAttributeIconSize 0", "hide empty members",
]
parents = []
for raw in result.stdout.splitlines():
    line = re.sub(r"\bjava\.(?:lang|util|io|time)\.", "", raw.strip())
    header = re.fullmatch(r"(.*)class (\w+)(?: extends (\w+))? \{", line)
    if header:
        modifiers, name, parent = header.groups()
        kind = "abstract class" if "abstract" in modifiers else "class"
        record = " <<record>>" if parent == "Record" else ""
        lines.append(f"{kind} {name}{record} {{")
        if parent in names:
            parents.append(f"{parent} <|-- {name}")
    elif line.endswith(";"):
        member = line[:-1]
        access = {"public": "+", "protected": "#", "private": "-"}
        first = member.split()[0]
        if first in access:
            member = member[len(first):].strip()
        static = "{static} " if member.startswith("static ") else ""
        member = re.sub(r"^(?:(?:static|final) )+", "", member)
        lines.append(f"  {static}{access.get(first, '~')}{member}")
    elif line == "}":
        lines.append(line)

lines.extend(parents)
lines.extend([
    'ConsoleApp --> "1" University : university',
    'University "1" o-- "0..*" Faculty : faculties',
    'University "1" --> "0..*" Employee : employees',
    'University "1" --> "0..*" Project : projects',
    'University "1" --> "0..*" Course : courses',
    'Faculty "1" *-- "1..*" Institute : кафедры',
    'Faculty "0..*" --> "1" Employee : dean',
    'ResearchAssociate "0..*" -- "1..*" Institute : affiliations',
    'Participation "0..*" --> "1" ResearchAssociate : researcher',
    'Participation "0..*" --> "1" Project : project',
    'Course "0..*" --> "1" Lecturer : lecturer',
    'note on link',
    '  Курс связан с одним преподавателем.',
    'end note',
    'note bottom of Participation',
    '  Связь сотрудника и проекта с атрибутом hours.',
    '  Пара researcher/project уникальна.',
    'end note',
    'note bottom of University',
    '  Факультетов может быть 0 до первого ввода.',
    '  Кафедры индексируются по имени.',
    'end note',
    "@enduml",
])
(root / "uml/classes.puml").write_text("\n".join(lines) + "\n", encoding="utf-8")
