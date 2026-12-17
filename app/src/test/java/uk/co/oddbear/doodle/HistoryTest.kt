package uk.co.oddbear.doodle
import org.junit.Test
import org.junit.Assert.*
class HistoryTest {
 @Test fun undoRedo(){val h=History<Int>();h.record(1);assertEquals(1,h.undo(2));assertEquals(2,h.redo(1))}
 @Test fun newEditClearsRedo(){val h=History<Int>();h.record(1);h.undo(2);h.record(3);assertNull(h.redo(4))}
 @Test fun emptyHistory(){assertNull(History<Int>().undo(1))}
}