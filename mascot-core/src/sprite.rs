//! Small props drawn beside the mascot: Zzz, hearts, question marks.
//! Stored as tiny bitmaps; the smooth looks trace them into rounded glyphs.

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub(crate) enum Sprite {
    Z,
    Zs,
    Spark,
    Plus,
    Arc1,
    Arc2,
    Arc1L,
    Arc2L,
}

impl Sprite {
    /// Rows of the bitmap: `#` is the prop's colour, `o` the dark tone, `.` empty.
    pub fn rows(self) -> &'static [&'static [u8]] {
        match self {
            Sprite::Z => &[b"####", b"..#.", b".#..", b"####"],
            Sprite::Zs => &[b"###", b".#.", b"###"],
            Sprite::Spark => &[b"..#..", b"..#..", b"##.##", b"..#..", b"..#.."],
            Sprite::Plus => &[b".#.", b"###", b".#."],
            Sprite::Arc1 => &[b"#.", b".#", b"#."],
            Sprite::Arc2 => &[b"#.", b".#", b".#", b".#", b"#."],
            Sprite::Arc1L => &[b".#", b"#.", b".#"],
            Sprite::Arc2L => &[b".#", b"#.", b"#.", b"#.", b".#"],
        }
    }

    /// The cell at (row, col), or `.` outside the bitmap.
    #[inline]
    pub fn cell(self, r: i32, q: i32) -> u8 {
        let rows = self.rows();
        if r < 0 || q < 0 || r as usize >= rows.len() {
            return b'.';
        }
        let row = rows[r as usize];
        if q as usize >= row.len() { b'.' } else { row[q as usize] }
    }
}
