from datetime import date
from uuid import uuid4

import pytest
from sqlalchemy import delete
from sqlalchemy.orm import Session

from app.models.institution import Program, University


@pytest.fixture
def searchable_university(database_engine):
    university_id, program_id = uuid4(), uuid4()
    verified_on = date(2026, 1, 15)
    university = University(
        id=university_id,
        name="Integration Campus",
        name_cn="实训测试大学",
        location="英国 · 测试城市",
        description="用于院校接口测试。",
        source_url="https://example.com/university",
        verified_on=verified_on,
        programs=[
            Program(
                id=program_id,
                name="MSc Community Design",
                name_cn="社区设计测试硕士",
                category="设计",
                degree_level="硕士",
                duration="1年",
                tuition="见官网",
                ielts="总分 6.5",
                academic_requirement="相关专业本科",
                source_url="https://example.com/program",
                verified_on=verified_on,
            )
        ],
    )
    with Session(database_engine) as session:
        session.add(university)
        session.commit()
    yield str(university_id), str(program_id)
    with database_engine.begin() as connection:
        connection.execute(delete(University).where(University.id == university_id))


def test_institution_search_returns_program_details_and_source(client, searchable_university):
    university_id, program_id = searchable_university
    for keyword in (" integration campus ", "实训测试大学", "社区设计测试硕士"):
        response = client.get("/institutions", params={"keyword": keyword})
        assert response.status_code == 200
        assert [item["id"] for item in response.json()] == [university_id]
        assert [item["id"] for item in response.json()[0]["programs"]] == [program_id]

    detail = client.get(f"/institutions/{university_id}/programs")
    assert detail.status_code == 200
    assert len(detail.json()) == 1
    program = detail.json()[0]
    assert program["id"] == program_id
    assert program["source_url"] == "https://example.com/program"
    assert program["verified_on"] == "2026-01-15"
    assert client.get(f"/institutions/{uuid4()}/programs").status_code == 404


def test_institution_search_treats_wildcard_characters_as_text(client, searchable_university):
    for keyword in ("Integration%Campus", "Integration_Campus"):
        response = client.get("/institutions", params={"keyword": keyword})
        assert response.status_code == 200
        assert response.json() == []
