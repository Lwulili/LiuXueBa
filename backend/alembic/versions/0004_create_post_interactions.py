"""Create persistent likes and favorites."""

import sqlalchemy as sa
from alembic import op

revision = "0004_create_post_interactions"
down_revision = "0003_create_comments"
branch_labels = None
depends_on = None


def upgrade() -> None:
    for table in ("post_likes", "post_favorites"):
        op.create_table(
            table,
            sa.Column("post_id", sa.Uuid(), nullable=False),
            sa.Column("user_id", sa.Uuid(), nullable=False),
            sa.ForeignKeyConstraint(["post_id"], ["posts.id"], ondelete="CASCADE"),
            sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
            sa.PrimaryKeyConstraint("post_id", "user_id"),
        )


def downgrade() -> None:
    op.drop_table("post_favorites")
    op.drop_table("post_likes")
