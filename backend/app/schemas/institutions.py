from datetime import date
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class ProgramResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: UUID
    university_id: UUID
    name: str
    name_cn: str
    category: str
    degree_level: str
    duration: str
    tuition: str
    ielts: str
    academic_requirement: str
    source_url: str
    verified_on: date


class UniversityResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: UUID
    name: str
    name_cn: str
    location: str
    description: str
    source_url: str
    verified_on: date
    programs: list[ProgramResponse] = Field(default_factory=list)
