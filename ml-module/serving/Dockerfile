FROM public.ecr.aws/lambda/python:3.11 
 
COPY requirements.txt ${LAMBDA_TASK_ROOT}/ 
RUN pip install -r requirements.txt 
 
COPY app.py training.py lambda_handler.py ${LAMBDA_TASK_ROOT}/ 
COPY model.json model_txn.json ${LAMBDA_TASK_ROOT}/ 
 
CMD ["lambda_handler.handler"] 
