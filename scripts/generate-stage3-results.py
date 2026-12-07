"""Reexecuta os fontes/correções e a VM. Saídas locais ficam em resultados/etapa3/."""
from pathlib import Path
import argparse
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'resultados/etapa3'

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--java', default='java')
    args = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT/'objetos').mkdir(exist_ok=True)
    scenarios = json.loads((ROOT/'testes/etapa3/cenarios.json').read_text(encoding='utf-8'))
    jar = 'dist/compilador-etapa3.jar'
    def execute(arguments, input=''):
        result = subprocess.run([args.java, '-jar', jar, *arguments], input=input, text=True,
                                encoding='utf-8', capture_output=True, cwd=ROOT, timeout=15)
        return {'exit':result.returncode,'stdout':result.stdout,'stderr':result.stderr}
    checks = 0
    runs = 0
    for case in scenarios:
        for number, step in enumerate(case['steps']):
            result = execute([step['source'], '--check'])
            assert result['exit'] == (0 if step['success'] else 1), (case['name'],step,result)
            assert not result['stderr'], result
            assert 'SEQUÊNCIA DE TOKENS' not in result['stdout'] and 'TABELA DE SÍMBOLOS' not in result['stdout'], result
            if step['error']:
                assert step['error'] in result['stdout'] and 'Erro semântico na linha ' in result['stdout'], result
            step['result'] = result
            checks += 1
        final = case['steps'][-1]['source']
        obj = f"resultados/etapa3/objetos/{case['name']}.lvm"
        generated = execute([final, '-o', obj])
        assert generated['exit'] == 0 and not generated['stderr'], generated
        case['compilation'] = generated
        case['object_file'] = obj
        case['object'] = (ROOT/obj).read_text(encoding='utf-8')
        for run in case['runs']:
            assert (ROOT/run['input_file']).read_text(encoding='utf-8') == run['input']
            result = execute(['--execute',obj],run['input'])
            assert result['exit']==0 and result['stdout']==run['output'] and not result['stderr'], (case['name'],run,result)
            run['result'] = result
            runs += 1
    (OUT/'resultados.json').write_text(json.dumps(scenarios,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(f'OK - {checks} analises, 7 objetos e {runs} execucoes conferidos.')

if __name__ == '__main__':
    main()
