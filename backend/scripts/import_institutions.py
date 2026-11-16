"""Import the checked-in one-year demonstration institution dataset."""

import json
import sys
from pathlib import Path

# Allow execution as ``python scripts/import_institutions.py`` from backend/.
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqlalchemy import delete

from app.core.config import get_settings
from app.db.session import Database
from app.models.institution import Program, University

DATA_FILE = Path(__file__).resolve().parents[1] / "data" / "institutions_demo.json"


def main() -> None:
    records = json.loads(DATA_FILE.read_text(encoding="utf-8"))
    database = Database(get_settings().database_url.get_secret_value())
    try:
        with database.sessions() as session:
            session.execute(delete(Program))
            session.execute(delete(University))
            for record in records:
                programs = record.pop("programs")
                university = University(**record)
                university.programs = [Program(**program) for program in programs]
                session.add(university)
            session.commit()
    finally:
        database.dispose()
    print(f"Imported {len(records)} universities from {DATA_FILE.name}.")


if __name__ == "__main__":
    main()
