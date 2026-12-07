// Generates every texture / item model / lang file of the mod (no external deps).
// Run from the project root:  node mod/tools/gen_assets.mjs
import fs from 'fs';
import zlib from 'zlib';
import path from 'path';

const OUT = path.resolve('mod/src/main/resources/assets/forgottensheep');
const mk = (p) => fs.mkdirSync(path.dirname(p), { recursive: true });

// ---------- PNG writer ----------
const crcTable = (() => {
  const t = [];
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c >>> 0;
  }
  return t;
})();
const crc32 = (buf) => {
  let c = 0xffffffff;
  for (const b of buf) c = crcTable[(c ^ b) & 255] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
};
const chunk = (type, data) => {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
};
class Img {
  constructor(w, h) {
    this.w = w;
    this.h = h;
    this.d = new Uint8Array(w * h * 4);
  }
  set(x, y, r, g, b, a = 255) {
    x = Math.round(x);
    y = Math.round(y);
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return;
    const i = (y * this.w + x) * 4;
    this.d[i] = Math.max(0, Math.min(255, r));
    this.d[i + 1] = Math.max(0, Math.min(255, g));
    this.d[i + 2] = Math.max(0, Math.min(255, b));
    this.d[i + 3] = a;
  }
  save(file) {
    mk(file);
    const raw = Buffer.alloc((this.w * 4 + 1) * this.h);
    for (let y = 0; y < this.h; y++) {
      raw[y * (this.w * 4 + 1)] = 0;
      Buffer.from(this.d.buffer, y * this.w * 4, this.w * 4).copy(raw, y * (this.w * 4 + 1) + 1);
    }
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(this.w, 0);
    ihdr.writeUInt32BE(this.h, 4);
    ihdr[8] = 8;
    ihdr[9] = 6;
    fs.writeFileSync(
      file,
      Buffer.concat([
        Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
        chunk('IHDR', ihdr),
        chunk('IDAT', zlib.deflateSync(raw)),
        chunk('IEND', Buffer.alloc(0)),
      ])
    );
  }
}
const hash = (x, y, s = 0) => {
  let h = (x * 374761393 + y * 668265263 + s * 982451653) >>> 0;
  h = ((h ^ (h >>> 13)) * 1274126177) >>> 0;
  return ((h ^ (h >>> 16)) >>> 0) / 4294967295;
};

// ---------- Boss texture (256x256 atlas) ----------
// regions: BLACK (0,0,128,128) CLOUD (128,0,128,128) WOOL (0,128,128,96) RED (128,128,64,64) EYE (192,128,64,64)
const boss = new Img(256, 256);
const glow = new Img(256, 256);
for (let y = 0; y < 256; y++)
  for (let x = 0; x < 256; x++) {
    const n = hash(x, y) * 2 - 1;
    if (x < 128 && y < 128) {
      const sheen = Math.max(0, Math.sin((x + y) * 0.17)) * 16 + Math.max(0, Math.sin(x * 0.4) * Math.cos(y * 0.23)) * 8;
      boss.set(x, y, 14 + n * 5 + sheen, 14 + n * 5 + sheen, 20 + n * 6 + sheen * 1.2);
    } else if (x >= 128 && y < 128) {
      const lx = x - 128;
      const swirl = Math.sin(lx * 0.33 + 2.2 * Math.sin(y * 0.19)) * Math.cos(y * 0.27 + Math.sin(lx * 0.11) * 2);
      const ring = Math.abs(Math.sin(Math.hypot(lx - 40, y - 40) * 0.5)) < 0.12 ? -40 : 0;
      const v = 188 + swirl * 28 + n * 7 + ring;
      boss.set(x, y, v, v - 1, v - 6);
    } else if (x < 128 && y >= 128 && y < 224) {
      const c = hash(Math.floor(x / 4), Math.floor(y / 4), 3);
      const v = 138 + c * 38 + n * 6;
      boss.set(x, y, v, v, v + 8);
    } else if (x >= 128 && x < 192 && y >= 128 && y < 192) {
      boss.set(x, y, 205 + n * 18, 38 + n * 8, 72 + n * 10);
      glow.set(x, y, 255, 60, 100, 255);
    } else if (x >= 192 && y >= 128 && y < 192) {
      boss.set(x, y, 255, 120, 80);
      glow.set(x, y, 255, 160 + n * 30, 110, 255);
    } else {
      boss.set(x, y, 10, 10, 14);
    }
  }
boss.save(`${OUT}/textures/entity/guardian.png`);
glow.save(`${OUT}/textures/entity/guardian_glow.png`);

// ---------- Armor layers (64x32) ----------
function armorTex(name, base, trim, accent) {
  for (const layer of [1, 2]) {
    const im = new Img(64, 32);
    for (let y = 0; y < 32; y++)
      for (let x = 0; x < 64; x++) {
        const n = hash(x, y, layer) * 2 - 1;
        let c = base.map((v) => v + n * 5);
        if (x % 8 === 0 || y % 8 === 0) c = trim;
        else if ((x + y) % 16 === 3) c = accent;
        else if (hash(Math.floor(x / 3), Math.floor(y / 3), 9) > 0.93) c = accent;
        im.set(x, y, c[0], c[1], c[2]);
      }
    im.save(`${OUT}/textures/models/armor/${name}_layer_${layer}.png`);
  }
}
armorTex('hero', [26, 24, 34], [225, 180, 50], [200, 30, 60]);
armorTex('future', [232, 240, 252], [40, 220, 255], [130, 90, 255]);

// ---------- Item icons ----------
const col = {
  k: [15, 12, 18], g: [235, 190, 60], r: [200, 30, 60], w: [245, 245, 255], c: [40, 220, 255],
  d: [60, 60, 72], y: [255, 240, 170], p: [160, 60, 220], n: [30, 28, 40],
};
function line(im, x0, y0, x1, y1, c, th = 1) {
  const steps = Math.ceil(Math.hypot(x1 - x0, y1 - y0) * 2);
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const x = x0 + (x1 - x0) * t;
    const y = y0 + (y1 - y0) * t;
    for (let dx = 0; dx < th; dx++) for (let dy = 0; dy < th; dy++) im.set(x + dx, y + dy, ...c);
  }
}
// Sword
{
  const im = new Img(16, 16);
  line(im, 13, 2, 3, 12, col.k, 3);
  line(im, 13, 2, 4, 11, col.w, 2);
  line(im, 13, 2, 5, 10, col.c, 1);
  line(im, 2, 8, 8, 14, col.g, 2); // guard
  line(im, 0, 15, 3, 12, col.r, 2); // grip
  im.set(14, 1, ...col.y);
  im.set(15, 0, ...col.w);
  im.save(`${OUT}/textures/item/chosen_sword.png`);
}
// Bow
{
  const im = new Img(16, 16);
  for (let a = -1.25; a <= 1.25; a += 0.02) {
    const x = 13 - 8.5 * Math.cos(a);
    const y = 8 + 7.8 * Math.sin(a);
    im.set(x, y, ...col.g);
    im.set(x + 1, y, ...col.r);
  }
  line(im, 10, 0.5, 10, 15.5, col.w, 1);
  line(im, 10, 8, 3, 8, col.c, 1);
  im.set(2, 8, ...col.w);
  im.set(3, 7, ...col.c);
  im.set(3, 9, ...col.c);
  im.save(`${OUT}/textures/item/chosen_bow.png`);
}
// Core of twelve hands
{
  const im = new Img(16, 16);
  for (let y = 0; y < 16; y++)
    for (let x = 0; x < 16; x++) {
      const d = Math.hypot(x - 7.5, y - 7.5);
      if (d < 3.2) im.set(x, y, ...(d < 1.6 ? col.w : col.c));
      else if (d < 4) im.set(x, y, ...col.k);
    }
  for (let i = 0; i < 12; i++) {
    const a = (i / 12) * Math.PI * 2;
    const x = 7.5 + Math.cos(a) * 6.3;
    const y = 7.5 + Math.sin(a) * 6.3;
    im.set(x, y, ...(i % 2 ? col.r : col.k));
    im.set(x + 1, y, ...(i % 2 ? col.r : col.k));
  }
  im.save(`${OUT}/textures/item/twelve_hands_core.png`);
}
// Armor icons
const ART = {
  helmet: [
    '..oooooooooooo..', '.oaaaaaaaaaaaao.', '.oabbbbbbbbbbao.', '.oabaaaaaaaabao.',
    '.oabaaccccaabao.', '.oabaaaaaaaabao.', '.oabaooaaooabao.', '.oaao......oaao.', '.ooo........ooo.',
  ],
  chestplate: [
    '..ooo......ooo..', '.oaaoo....ooaao.', '.oabaoooooooabao', '.oabaaaaaaaaabo.',
    '..oabaaaccaaabo.', '..oabaaccccaabo.', '..oabaaaccaaabo.', '..oabbbbbbbbbbo.',
    '..oaaaaaaaaaaao.', '...ooooooooooo..',
  ],
  leggings: [
    '..oooooooooooo..', '..oabbbbbbbbao..', '..oaaaaaaaaaao..', '..oabaaccaaabo..',
    '..oaaao..oaaao..', '..oabao..oabao..', '..oabao..oabao..', '..oaaao..oaaao..',
    '..oabao..oabao..', '..oaaao..oaaao..', '..oooo....oooo..',
  ],
  boots: [
    '................', '................', '................', '..ooo......ooo..',
    '..oao......oao..', '..oao......oao..', '.oabo......obao.', '.oaabo....obaao.',
    '.obbbbo..obbbbo.', '.oaaaaoo.ooaaaao', '..oooooo..oooooo',
  ],
};
function armorIcon(set, pal) {
  for (const [piece, rows] of Object.entries(ART)) {
    const im = new Img(16, 16);
    const pad = piece === 'boots' ? 2 : 3;
    rows.forEach((row, ry) => {
      for (let x = 0; x < 16; x++) {
        const ch = row[x] ?? '.';
        if (ch !== '.') im.set(x, ry + pad, ...pal[ch]);
      }
    });
    im.save(`${OUT}/textures/item/${set}_${piece}.png`);
  }
}
armorIcon('hero', { o: [12, 10, 16], a: [38, 36, 50], b: [225, 180, 50], c: [210, 30, 64] });
armorIcon('future', { o: [60, 72, 96], a: [236, 243, 255], b: [40, 220, 255], c: [130, 90, 255] });

// ---------- Item models ----------
const models = {
  chosen_sword: ['minecraft:item/handheld'],
  chosen_bow: ['minecraft:item/bow'],
  twelve_hands_core: ['minecraft:item/generated'],
};
for (const s of ['hero', 'future']) for (const p of ['helmet', 'chestplate', 'leggings', 'boots']) models[`${s}_${p}`] = ['minecraft:item/generated'];
for (const [name, [parent]] of Object.entries(models)) {
  const f = `${OUT}/models/item/${name}.json`;
  mk(f);
  fs.writeFileSync(f, JSON.stringify({ parent, textures: { layer0: `forgottensheep:item/${name}` } }, null, 2));
}

// ---------- Lang ----------
const lang = {
  'itemGroup.forgottensheep': 'แกะผู้ยิ่งใหญ่',
  'item.forgottensheep.chosen_sword': 'ดาบผู้ถูกเลือก',
  'item.forgottensheep.chosen_bow': 'ธนูผู้ถูกเลือก',
  'item.forgottensheep.twelve_hands_core': 'แก่นสิบสองกร',
  'item.forgottensheep.hero_helmet': 'เกราะของวีรบุรุษ - หมวก',
  'item.forgottensheep.hero_chestplate': 'เกราะของวีรบุรุษ - เสื้อเกราะ',
  'item.forgottensheep.hero_leggings': 'เกราะของวีรบุรุษ - กางเกง',
  'item.forgottensheep.hero_boots': 'เกราะของวีรบุรุษ - รองเท้า',
  'item.forgottensheep.future_helmet': 'เกราะจากอนาคต - หมวก',
  'item.forgottensheep.future_chestplate': 'เกราะจากอนาคต - เสื้อเกราะ',
  'item.forgottensheep.future_leggings': 'เกราะจากอนาคต - กางเกง',
  'item.forgottensheep.future_boots': 'เกราะจากอนาคต - รองเท้า',
  'entity.forgottensheep.great_sheep': 'อยากยิ่งใหญ่',
  'entity.forgottensheep.forgotten_guardian': 'ผู้ยิ่งใหญ่ที่ถูกลืม',
};
for (const l of ['en_us', 'th_th']) {
  const f = `${OUT}/lang/${l}.json`;
  mk(f);
  fs.writeFileSync(f, JSON.stringify(lang, null, 2));
}
const mcmeta = path.resolve('mod/src/main/resources/pack.mcmeta');
fs.writeFileSync(mcmeta, JSON.stringify({ pack: { description: 'The Forgotten Great One', pack_format: 15 } }, null, 2));
console.log('assets generated');
