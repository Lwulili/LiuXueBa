"""Add administrator controlled post visibility."""

import sqlalchemy as sa
from alembic import op

revision = "0006_add_post_visibility"
down_revision = "0005_create_institutions"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("posts", sa.Column("is_hidden", sa.Boolean(), server_default=sa.false(), nullable=False))


def downgrade() -> None:
    op.drop_column("posts", "is_hidden")
