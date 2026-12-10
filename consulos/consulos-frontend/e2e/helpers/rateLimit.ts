import { execSync } from 'node:child_process'

const REDIS_PASSWORD = process.env.REDIS_PASSWORD ?? 'redis_dev_pass'

/** Supprime les compteurs rate_limit:login:* (5 tentatives / 15 min). */
export function clearLoginRateLimit(): void {
  const commands = [
    `docker exec econsulos-redis-devport redis-cli -a ${REDIS_PASSWORD} --no-auth-warning EVAL "local k=redis.call('KEYS','rate_limit:login:*'); for i=1,#k do redis.call('DEL',k[i]) end; return #k" 0`,
    `docker exec econsulos-redis-1 redis-cli -a ${REDIS_PASSWORD} --no-auth-warning EVAL "local k=redis.call('KEYS','rate_limit:login:*'); for i=1,#k do redis.call('DEL',k[i]) end; return #k" 0`,
  ]
  for (const command of commands) {
    try {
      execSync(command, { encoding: 'utf8', timeout: 15_000, stdio: 'pipe' })
      return
    } catch {
      // conteneur suivant
    }
  }
}
