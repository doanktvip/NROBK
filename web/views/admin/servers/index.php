<?php
$liveHealthMap = is_array($liveHealth ?? null) ? $liveHealth : [];
?>
<?php if (empty($servers)): ?>
    <div class="card">
        <p class="text-muted">Chưa có máy chủ nào được cấu hình.</p>
    </div>
<?php else: ?>
    <div class="stack stack--md">
        <?php foreach ($servers as $sv): ?>
            <?php
            $svId          = (int) $sv['id'];
            $savedSeconds  = max(10, (int) ($sv['maintenance_seconds'] ?? 60));
            $isMinutesUnit = $savedSeconds >= 60 && ($savedSeconds % 60) === 0;
            $displayDur    = $isMinutesUnit ? (int) ($savedSeconds / 60) : $savedSeconds;
            $displayUnit   = $isMinutesUnit ? 'minutes' : 'seconds';
            $autoEnabled   = (int) ($sv['auto_maintenance_enabled'] ?? 0) === 1;
            $autoTime      = (string) ($sv['auto_maintenance_time'] ?? '');
            $health        = $liveHealthMap[$svId] ?? null;
            $isCountdown   = is_array($health) && !empty($health['maintenance_countdown']) && (int) ($health['maintenance_remaining_seconds'] ?? 0) > 0;
            $remainSec     = $isCountdown ? (int) $health['maintenance_remaining_seconds'] : 0;
            ?>
            <div class="card">
                <div style="display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 14px;">
                    <div>
                        <h2 class="card__title" style="margin-bottom: 4px;">
                            #<?= $svId ?> — <?= e((string) $sv['name']) ?>
                        </h2>
                        <div class="text-muted" style="font-size: 0.85rem;">
                            Endpoint: <span class="tabular"><?= e((string) $sv['ip']) ?>:<?= (int) $sv['port'] ?></span>
                            &middot; DB: <code><?= e((string) $sv['db_name']) ?></code>
                            <?php if ($autoEnabled && $autoTime !== ''): ?>
                                &middot; Tự động: <strong class="tabular"><?= e($autoTime) ?></strong> hằng ngày
                            <?php endif; ?>
                        </div>
                    </div>
                    <div style="display: flex; flex-wrap: wrap; gap: 8px; align-items: center;">
                        <span class="badge <?= (int) $sv['is_active'] === 1 ? 'badge--gold' : 'badge--orange' ?>">
                            <?= (int) $sv['is_active'] === 1 ? 'Đang bật' : 'Đang tắt' ?>
                        </span>
                        <span class="badge <?= (int) $sv['is_maintenance'] === 1 ? 'badge--orange' : 'badge--gold' ?>">
                            <?= (int) $sv['is_maintenance'] === 1 ? 'Đang bảo trì' : 'Bình thường' ?>
                        </span>
                        <?php if ($isCountdown): ?>
                            <span class="badge badge--orange tabular" data-maintenance-countdown="<?= $remainSec ?>">
                                Còn <?= $remainSec ?>s
                            </span>
                        <?php endif; ?>
                        <form method="POST" action="<?= e(url('/admin/servers/' . $svId . '/toggle-active')) ?>" data-confirm="Thay đổi trạng thái bật/tắt máy chủ này?">
                            <?= \App\Core\Csrf::field() ?>
                            <button class="btn btn--ghost" type="submit" style="padding: 6px 10px; font-size: 0.82rem;">Bật/Tắt</button>
                        </form>
                        <?php $isMaint = (int) $sv['is_maintenance'] === 1; ?>
                        <form method="POST" action="<?= e(url('/admin/servers/' . $svId . '/toggle-maintenance')) ?>" data-confirm="<?= $isMaint ? 'Tắt chế độ bảo trì và hủy đếm ngược (nếu đang chạy) trên máy chủ này?' : 'Bắt đầu đếm ngược bảo trì máy chủ này theo thời gian đã cài đặt?' ?>">
                            <?= \App\Core\Csrf::field() ?>
                            <button class="btn <?= $isMaint ? 'btn--ghost' : 'btn--danger' ?>" type="submit" style="padding: 6px 10px; font-size: 0.82rem;"><?= $isMaint ? 'Tắt bảo trì' : 'Bảo trì' ?></button>
                        </form>
                    </div>
                </div>

                <form method="POST" action="<?= e(url('/admin/servers/' . $svId . '/update')) ?>" class="grid grid--4" style="gap: 12px; align-items: end;">
                    <?= \App\Core\Csrf::field() ?>
                    <div class="form-group">
                        <label class="form-label" for="sv-name-<?= $svId ?>">Tên máy chủ</label>
                        <input id="sv-name-<?= $svId ?>" class="form-input" type="text" name="name" maxlength="100" required value="<?= e((string) $sv['name']) ?>">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="sv-exp-<?= $svId ?>">Hệ số EXP</label>
                        <input id="sv-exp-<?= $svId ?>" class="form-input" type="number" name="exp_rate" min="1" required value="<?= (int) $sv['exp_rate'] ?>">
                    </div>
                    <div class="form-group">
                        <label class="form-label" for="sv-max-<?= $svId ?>">Giới hạn người chơi</label>
                        <input id="sv-max-<?= $svId ?>" class="form-input" type="number" name="max_player" min="1" required value="<?= (int) $sv['max_player'] ?>">
                    </div>
                    <div class="form-group" style="display: flex; gap: 8px; align-items: end;">
                        <div style="flex: 1;">
                            <label class="form-label" for="sv-sort-<?= $svId ?>">Thứ tự</label>
                            <input id="sv-sort-<?= $svId ?>" class="form-input" type="number" name="sort_order" min="0" required value="<?= (int) $sv['sort_order'] ?>">
                        </div>
                        <button class="btn btn--primary" type="submit">Lưu</button>
                    </div>
                </form>

                <div style="border-top: 1px solid rgba(255,255,255,0.08); margin-top: 14px; padding-top: 14px;">
                    <form method="POST" action="<?= e(url('/admin/servers/' . $svId . '/maintenance-config')) ?>" class="grid grid--4" style="gap: 12px; align-items: end;">
                        <?= \App\Core\Csrf::field() ?>
                        <div class="form-group">
                            <label class="form-label" for="sv-cfg-dur-<?= $svId ?>">Thời gian mặc định</label>
                            <input id="sv-cfg-dur-<?= $svId ?>" class="form-input" type="number" name="duration" min="1" max="86400" value="<?= $displayDur ?>" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="sv-cfg-unit-<?= $svId ?>">Đơn vị</label>
                            <select id="sv-cfg-unit-<?= $svId ?>" class="form-input" name="unit">
                                <option value="seconds" <?= $displayUnit === 'seconds' ? 'selected' : '' ?>>Giây</option>
                                <option value="minutes" <?= $displayUnit === 'minutes' ? 'selected' : '' ?>>Phút</option>
                            </select>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="sv-cfg-auto-<?= $svId ?>">Bảo trì tự động hằng ngày</label>
                            <select id="sv-cfg-auto-<?= $svId ?>" class="form-input" name="auto_maintenance_enabled">
                                <option value="0" <?= !$autoEnabled ? 'selected' : '' ?>>Tắt</option>
                                <option value="1" <?= $autoEnabled ? 'selected' : '' ?>>Bật</option>
                            </select>
                        </div>
                        <div class="form-group" style="display: flex; gap: 8px; align-items: end;">
                            <div style="flex: 1;">
                                <label class="form-label" for="sv-cfg-time-<?= $svId ?>">Giờ tự động</label>
                                <input id="sv-cfg-time-<?= $svId ?>" class="form-input" type="time" name="auto_maintenance_time" value="<?= e($autoTime !== '' ? $autoTime : '04:30') ?>">
                            </div>
                            <button class="btn btn--primary" type="submit">Lưu cài đặt</button>
                        </div>
                    </form>
                    <div class="text-muted" style="font-size: 0.82rem; margin-top: 8px;">
                        Chỉ lưu cài đặt (chưa chạy bảo trì ngay). Khi bấm nút Bảo trì ở góc trên, server sẽ đếm ngược theo thời gian đã lưu và tự thông báo 10 lần rải đều.
                    </div>
                </div>
            </div>
        <?php endforeach; ?>
    </div>
<?php endif; ?>
