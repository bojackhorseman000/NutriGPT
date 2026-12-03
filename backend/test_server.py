import unittest, tempfile
from pathlib import Path
from unittest.mock import patch
import server
class Test(unittest.TestCase):
    def test_meal(self):
        mode,b=server.make_request({'mode':'meal','text':'2 yumurta'})
        self.assertEqual(mode,'meal');self.assertFalse(b['store']);self.assertTrue(b['text']['format']['strict'])
    def test_bad(self):
        for d in ({'mode':'meal'}, {'mode':'unknown'}, {'mode':'meal','image':'abc'}, {'mode':'coach','summary':[]}):
            with self.assertRaises(ValueError):server.make_request(d)
    def test_decode(self):
        r={'status':'completed','output':[{'type':'message','content':[{'type':'output_text','text':'{"name":"Yumurta","kcal":140,"protein":12,"carbs":1,"fat":10,"note":"Tahmin"}'}]}]}
        self.assertEqual(server.decode('meal',r)['meal']['kcal'],140)
        r['output'][0]['content'][0]['text']=r['output'][0]['content'][0]['text'].replace('140','-1')
        with self.assertRaises(ValueError):server.decode('meal',r)
    def test_quota(self):
        with tempfile.TemporaryDirectory() as d, patch.object(server,'DB',Path(d)/'q.db'), patch.object(server,'LIMIT',2):
            self.assertTrue(server.reserve());self.assertTrue(server.reserve());self.assertFalse(server.reserve())
if __name__=='__main__':unittest.main()
