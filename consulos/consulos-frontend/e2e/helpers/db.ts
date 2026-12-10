import pg from 'pg'
import { DB } from './env'

const pool = new pg.Pool({ ...DB, max: 4 })

export async function query<T extends pg.QueryResultRow = pg.QueryResultRow>(
  sql: string,
  params: unknown[] = [],
): Promise<T[]> {
  const result = await pool.query<T>(sql, params)
  return result.rows
}

export async function closePool(): Promise<void> {
  await pool.end()
}
