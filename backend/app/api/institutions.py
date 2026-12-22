from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, HTTPException, Query, status
from sqlalchemy import or_, select
from sqlalchemy.orm import joinedload

from app.api.dependencies import SessionDependency
from app.models.institution import Program, University
from app.schemas.institutions import ProgramResponse, UniversityResponse

router = APIRouter(prefix="/institutions", tags=["院校专业"])


@router.get("", response_model=list[UniversityResponse])
def list_institutions(
    session: SessionDependency,
    keyword: Annotated[str | None, Query(max_length=80)] = None,
) -> list[University]:
    statement = select(University).options(joinedload(University.programs)).order_by(University.name_cn)
    if keyword and keyword.strip():
        value = f"%{keyword.strip()}%"
        statement = statement.where(
            or_(
                University.name.ilike(value),
                University.name_cn.ilike(value),
                University.programs.any(
                    or_(
                        Program.name.ilike(value),
                        Program.name_cn.ilike(value),
                        Program.category.ilike(value),
                    )
                ),
            )
        )
    return list(session.scalars(statement).unique().all())


@router.get("/{university_id}/programs", response_model=list[ProgramResponse])
def list_programs(university_id: UUID, session: SessionDependency) -> list[Program]:
    if session.get(University, university_id) is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="院校不存在")
    return list(
        session.scalars(
            select(Program).where(Program.university_id == university_id).order_by(Program.name_cn)
        ).all()
    )
