from datetime import date
from uuid import UUID, uuid4

from sqlalchemy import Date, ForeignKey, String, Text, UniqueConstraint
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.db.base import Base


class University(Base):
    __tablename__ = "universities"

    id: Mapped[UUID] = mapped_column(primary_key=True, default=uuid4)
    name: Mapped[str] = mapped_column(String(160))
    name_cn: Mapped[str] = mapped_column(String(80))
    location: Mapped[str] = mapped_column(String(120))
    description: Mapped[str] = mapped_column(Text)
    source_url: Mapped[str] = mapped_column(String(500))
    verified_on: Mapped[date] = mapped_column(Date)
    programs: Mapped[list["Program"]] = relationship(cascade="all, delete-orphan")


class Program(Base):
    __tablename__ = "programs"
    __table_args__ = (UniqueConstraint("university_id", "name", name="uq_program_university_name"),)

    id: Mapped[UUID] = mapped_column(primary_key=True, default=uuid4)
    university_id: Mapped[UUID] = mapped_column(ForeignKey("universities.id", ondelete="CASCADE"), index=True)
    name: Mapped[str] = mapped_column(String(180))
    name_cn: Mapped[str] = mapped_column(String(100))
    category: Mapped[str] = mapped_column(String(80))
    degree_level: Mapped[str] = mapped_column(String(40))
    duration: Mapped[str] = mapped_column(String(40))
    tuition: Mapped[str] = mapped_column(String(100))
    ielts: Mapped[str] = mapped_column(String(100))
    academic_requirement: Mapped[str] = mapped_column(String(500))
    source_url: Mapped[str] = mapped_column(String(500))
    verified_on: Mapped[date] = mapped_column(Date)
