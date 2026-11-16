from datetime import datetime
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field, field_validator


class CommentCreateRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)

    content: str = Field(min_length=1, max_length=2000)

    @field_validator("content")
    @classmethod
    def trim_required_content(cls, value: str) -> str:
        content = value.strip()
        if not content:
            raise ValueError("评论内容不能为空")
        return content


class CommentResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    post_id: UUID
    author_id: UUID
    author_nickname: str
    content: str
    created_at: datetime
