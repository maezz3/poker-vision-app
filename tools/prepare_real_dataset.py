#!/usr/bin/env python3
"""Собирает YOLO-датасет для fine-tune из экспорта X-AnyLabeling.

Ожидается папка, полученная в X-AnyLabeling через
«Export Annotations -> Export YOLO Annotations -> YOLO HBB» с включённой опцией
«Save with images?»: рядом с каждым изображением лежит одноимённый .txt с разметкой
(класс + нормированные cx, cy, w, h).

Скрипт:
  * проверяет метки (5 полей, class_id 0..51, координаты в 0..1, w/h > 0);
  * удаляет точные дубликаты изображений (по SHA-256);
  * предупреждает о дубликатах классов в одном фото (для реальной колоды это ошибка);
  * перемешивает фото и делит на train/val/test (по умолчанию 70/15/15);
  * копирует изображения и метки в images/{train,val,test} и labels/{train,val,test};
  * пишет data.yaml с нашими 52 классами.

Запуск (пример):
    python prepare_real_dataset.py --source export_real --output dataset_real --overwrite
"""

from __future__ import annotations

import argparse
import hashlib
import random
import shutil
import sys
from collections import Counter
from pathlib import Path

# Порядок классов должен совпадать с app/src/main/kotlin/.../ml/YoloPostProcessor.kt
CLASS_NAMES: list[str] = [
    "10C", "10D", "10H", "10S",
    "2C", "2D", "2H", "2S",
    "3C", "3D", "3H", "3S",
    "4C", "4D", "4H", "4S",
    "5C", "5D", "5H", "5S",
    "6C", "6D", "6H", "6S",
    "7C", "7D", "7H", "7S",
    "8C", "8D", "8H", "8S",
    "9C", "9D", "9H", "9S",
    "AC", "AD", "AH", "AS",
    "JC", "JD", "JH", "JS",
    "KC", "KD", "KH", "KS",
    "QC", "QD", "QH", "QS",
]
IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".bmp", ".webp"}


def parse_label_file(path: Path) -> tuple[list[tuple[int, float, float, float, float]], list[str]]:
    boxes: list[tuple[int, float, float, float, float]] = []
    errors: list[str] = []
    for line_no, raw in enumerate(path.read_text(encoding="utf-8-sig").splitlines(), start=1):
        line = raw.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) != 5:
            errors.append(f"{path.name}:{line_no}: ожидалось 5 полей, получено {len(parts)}")
            continue
        try:
            cls = int(parts[0])
            cx, cy, w, h = (float(v) for v in parts[1:])
        except ValueError:
            errors.append(f"{path.name}:{line_no}: нечисловые значения: {line}")
            continue
        if not 0 <= cls < len(CLASS_NAMES):
            errors.append(f"{path.name}:{line_no}: class_id {cls} вне диапазона 0..51")
            continue
        if not all(0.0 <= v <= 1.0 for v in (cx, cy, w, h)):
            errors.append(f"{path.name}:{line_no}: координаты вне 0..1: {line}")
            continue
        if w <= 0 or h <= 0:
            errors.append(f"{path.name}:{line_no}: нулевая ширина/высота: {line}")
            continue
        boxes.append((cls, cx, cy, w, h))
    return boxes, errors


def file_sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description="Подготовка YOLO-датасета из экспорта X-AnyLabeling (YOLO HBB)")
    parser.add_argument("--source", required=True, type=Path, help="Папка экспорта X-AnyLabeling (изображения + .txt)")
    parser.add_argument("--output", required=True, type=Path, help="Куда собрать готовый dataset_real")
    parser.add_argument("--train", type=float, default=0.70, help="Доля train (по умолчанию 0.70)")
    parser.add_argument("--val", type=float, default=0.15, help="Доля val (по умолчанию 0.15)")
    parser.add_argument("--test", type=float, default=0.15, help="Доля test (по умолчанию 0.15)")
    parser.add_argument("--seed", type=int, default=42, help="Seed перемешивания")
    parser.add_argument("--overwrite", action="store_true", help="Удалить существующую --output папку перед сборкой")
    args = parser.parse_args()

    source = args.source.resolve()
    output = args.output.resolve()
    if not source.is_dir():
        print(f"ОШИБКА: папка экспорта не найдена: {source}", file=sys.stderr)
        return 1
    ratio_sum = args.train + args.val + args.test
    if abs(ratio_sum - 1.0) > 1e-6:
        print(f"ОШИБКА: доли train+val+test должны давать 1.0, сейчас {ratio_sum}", file=sys.stderr)
        return 1
    if output.exists():
        if not args.overwrite:
            print(f"ОШИБКА: {output} уже существует. Добавь --overwrite, чтобы пересобрать.", file=sys.stderr)
            return 1
        shutil.rmtree(output)

    images = sorted(p for p in source.rglob("*") if p.is_file() and p.suffix.lower() in IMAGE_EXTENSIONS)
    if not images:
        print(f"ОШИБКА: в {source} нет изображений. Экспортируй с галочкой «Save with images?».", file=sys.stderr)
        return 1

    pairs: list[tuple[Path, Path, list[tuple[int, float, float, float, float]]]] = []
    errors: list[str] = []
    missing_labels: list[Path] = []
    for image in images:
        label = image.with_suffix(".txt")
        if not label.is_file():
            missing_labels.append(image)
            continue
        boxes, label_errors = parse_label_file(label)
        errors.extend(label_errors)
        pairs.append((image, label, boxes))

    if missing_labels:
        print(f"ВНИМАНИЕ: без .txt пропущено изображений: {len(missing_labels)} (первые: {[p.name for p in missing_labels[:5]]})")
    if errors:
        print(f"ОШИБКА: найдено ошибок в метках: {len(errors)}. Первые 20:", file=sys.stderr)
        for err in errors[:20]:
            print("  ", err, file=sys.stderr)
        return 1
    if not pairs:
        print("ОШИБКА: не найдено ни одной пары изображение + .txt", file=sys.stderr)
        return 1

    # Точные дубликаты изображений не должны попасть в датасет (утечка train/test).
    unique_pairs = []
    seen_hashes: dict[str, Path] = {}
    duplicates: list[tuple[Path, Path]] = []
    for image, label, boxes in pairs:
        digest = file_sha256(image)
        if digest in seen_hashes:
            duplicates.append((image, seen_hashes[digest]))
            continue
        seen_hashes[digest] = image
        unique_pairs.append((image, label, boxes))
    pairs = unique_pairs
    if duplicates:
        print(f"ВНИМАНИЕ: удалено точных дубликатов изображений: {len(duplicates)}")
        for dup, original in duplicates[:5]:
            print(f"  дубль {dup.name} == {original.name}")

    # Проверка содержимого
    class_counts: Counter[int] = Counter()
    boxes_per_image: Counter[int] = Counter()
    images_with_duplicate_class: list[Path] = []
    out_of_bounds = 0
    empty_labels = 0
    for image, _label, boxes in pairs:
        boxes_per_image[len(boxes)] += 1
        if not boxes:
            empty_labels += 1
        class_ids = [b[0] for b in boxes]
        if len(set(class_ids)) != len(class_ids):
            images_with_duplicate_class.append(image)
        for cls, cx, cy, w, h in boxes:
            class_counts[cls] += 1
            if cx - w / 2 < -0.002 or cy - h / 2 < -0.002 or cx + w / 2 > 1.002 or cy + h / 2 > 1.002:
                out_of_bounds += 1

    n = len(pairs)
    n_val = round(n * args.val)
    n_test = round(n * args.test)
    n_train = n - n_val - n_test
    if min(n_train, n_val, n_test) <= 0:
        print(f"ОШИБКА: слишком мало фото для такого разбиения (n={n}, train={n_train}, val={n_val}, test={n_test})", file=sys.stderr)
        return 1

    rng = random.Random(args.seed)
    rng.shuffle(pairs)
    splits = {
        "test": pairs[:n_test],
        "val": pairs[n_test:n_test + n_val],
        "train": pairs[n_test + n_val:],
    }

    (output / "images").mkdir(parents=True, exist_ok=True)
    (output / "labels").mkdir(parents=True, exist_ok=True)
    index = 0
    split_boxes: dict[str, int] = {}
    split_classes: dict[str, set[int]] = {"train": set(), "val": set(), "test": set()}
    for split_name, split_pairs in splits.items():
        img_dir = output / "images" / split_name
        lbl_dir = output / "labels" / split_name
        img_dir.mkdir(parents=True, exist_ok=True)
        lbl_dir.mkdir(parents=True, exist_ok=True)
        boxes_in_split = 0
        for image, _label, boxes in split_pairs:
            index += 1
            stem = f"real_{index:05d}"
            dst_image = img_dir / f"{stem}{image.suffix.lower()}"
            dst_label = lbl_dir / f"{stem}.txt"
            shutil.copy2(image, dst_image)
            lines = [
                f"{cls} {cx:.6f} {cy:.6f} {w:.6f} {h:.6f}"
                for cls, cx, cy, w, h in boxes
            ]
            dst_label.write_text("\n".join(lines) + ("\n" if lines else ""), encoding="utf-8")
            boxes_in_split += len(boxes)
            split_classes[split_name].update(cls for cls, *_ in boxes)
        split_boxes[split_name] = boxes_in_split

    # data.yaml
    names_block = "\n".join(f"  {i}: {name}" for i, name in enumerate(CLASS_NAMES))
    data_yaml = (
        f"path: {output.as_posix()}\n"
        f"train: images/train\n"
        f"val: images/val\n"
        f"test: images/test\n"
        f"nc: {len(CLASS_NAMES)}\n"
        f"names:\n{names_block}\n"
    )
    (output / "data.yaml").write_text(data_yaml, encoding="utf-8")

    print("\n=== ГОТОВО ===")
    print(f"Папка датасета: {output}")
    print(f"data.yaml:      {output / 'data.yaml'}")
    print(f"Фото: всего {n}, train {len(splits['train'])}, val {len(splits['val'])}, test {len(splits['test'])}")
    print(f"Рамок: всего {sum(class_counts.values())}, train {split_boxes['train']}, val {split_boxes['val']}, test {split_boxes['test']}")
    print(f"Рамок на фото (распределение): {dict(sorted(boxes_per_image.items()))}")
    print(f"Пустых меток (негативов): {empty_labels}; рамок, выходящих за границы: {out_of_bounds}")
    print(f"Классов с примерами: {len(class_counts)}/52")
    if class_counts:
        rarest = sorted((class_counts[c], CLASS_NAMES[c]) for c in range(len(CLASS_NAMES)))
        print(f"Минимум/максимум на класс: {rarest[0][0]} ({rarest[0][1]}) / {rarest[-1][0]} ({rarest[-1][1]})")
        print("Самые редкие 8 классов:", ", ".join(f"{name}={cnt}" for cnt, name in rarest[:8]))
        zero = [CLASS_NAMES[i] for i in range(len(CLASS_NAMES)) if class_counts[i] == 0]
        if zero:
            print("ВНИМАНИЕ: нет примеров классов:", ", ".join(zero))
        low = [f"{name}={cnt}" for cnt, name in rarest if 0 < cnt < 10]
        if low:
            print("ВНИМАНИЕ: меньше 10 примеров у классов:", ", ".join(low))
    for split_name in ("train", "val", "test"):
        missing = [CLASS_NAMES[i] for i in range(len(CLASS_NAMES)) if i not in split_classes[split_name]]
        if missing:
            print(f"ВНИМАНИЕ: в {split_name} нет классов: {', '.join(missing)}")
    if images_with_duplicate_class:
        print(f"ВНИМАНИЕ: одинаковый класс карты дважды на одном фото: {len(images_with_duplicate_class)} фото. Проверь разметку:")
        for image in images_with_duplicate_class[:10]:
            print("  ", image.relative_to(source))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
